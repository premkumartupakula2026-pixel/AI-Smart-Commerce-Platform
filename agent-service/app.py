"""Read-only agent workflow: model-selected search parameters, bounded tools and verified shortlist."""
import os
import re
from decimal import Decimal
from typing import TypedDict

import httpx
from fastapi import FastAPI, HTTPException
from langchain_core.tools import tool
from langgraph.graph import StateGraph, START, END
from pydantic import BaseModel, Field

CATEGORIES = {"electronics", "home-kitchen", "groceries", "fashion", "beauty", "sports-fitness", "travel",
              "furniture-decor", "gaming", "books-stationery", "automotive", "pet-supplies"}
CATALOG_URL = os.getenv("CATALOG_URL", "http://backend:8080").rstrip("/")


class Request(BaseModel):
    category: str
    budget: Decimal = Field(gt=0, le=1000000)
    preference: str = Field(default="", max_length=240)


class State(TypedDict, total=False):
    category: str
    budget: Decimal
    preference: str
    keywords: str
    ranking: str
    mode: str
    products: list
    trace: list[str]
    summary: dict


@tool
def catalog_search(category: str, budget: float, keywords: str = "", ranking: str = "price") -> list:
    """Read up to 50 in-stock products in an explicit category and budget with optional search terms."""
    params = {"category": category, "maxPrice": budget, "inStock": "true",
              "page": 0, "size": 50, "sort": ranking, "direction": "desc" if ranking == "rating" else "asc"}
    if keywords:
        params["search"] = keywords
    result = httpx.get(f"{CATALOG_URL}/api/products", params=params, timeout=6.0)
    result.raise_for_status()
    return result.json()["content"]


def model_plan(preference: str) -> tuple[str, str] | None:
    key = os.getenv("GEMINI_API_KEY", "")
    model = os.getenv("GEMINI_MODEL", "gemini-2.0-flash")
    if not key or not preference or not re.fullmatch(r"[a-zA-Z0-9._-]+", model):
        return None
    declaration = {"name": "plan_catalog_search", "description": "Extract optional product keywords and ranking. Never change category or budget.",
                   "parameters": {"type": "OBJECT", "properties": {
                       "keywords": {"type": "STRING", "description": "Short product keywords or empty string"},
                       "ranking": {"type": "STRING", "enum": ["price", "rating"]}},
                       "required": ["keywords", "ranking"]}}
    try:
        response = httpx.post(
            f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent",
            headers={"x-goog-api-key": key},
            json={"contents": [{"parts": [{"text": "Use only plan_catalog_search. Extract concrete product terms from this preference; do not invent products or alter the budget: " + preference}]}],
                  "tools": [{"functionDeclarations": [declaration]}],
                  "toolConfig": {"functionCallingConfig": {"mode": "ANY", "allowedFunctionNames": ["plan_catalog_search"]}}},
            timeout=7.0)
        response.raise_for_status()
        for part in response.json()["candidates"][0]["content"]["parts"]:
            call = part.get("functionCall", {})
            if call.get("name") != "plan_catalog_search":
                continue
            args = call.get("args", {})
            keywords = args.get("keywords")
            ranking = args.get("ranking")
            if isinstance(keywords, str) and len(keywords) <= 100 and ranking in {"price", "rating"}:
                return keywords.strip(), ranking
    except (httpx.HTTPError, KeyError, IndexError, TypeError, ValueError):
        pass
    return None


def plan(state: State) -> dict:
    if state["category"] not in CATEGORIES or not (0 < state["budget"] <= 1000000):
        raise ValueError("Invalid category or budget")
    preference = state.get("preference", "").strip()
    chosen = model_plan(preference)
    if chosen is not None:
        keywords, ranking = chosen
        return {"keywords": keywords, "ranking": ranking, "mode": "Gemini function-selected search + LangGraph",
                "trace": ["validate_request", "Gemini plan_catalog_search"]}
    # Explicit preference remains a literal, bounded database search. Do not silently drop it.
    return {"keywords": preference[:100], "ranking": "price",
            "mode": "Deterministic LangGraph workflow (no successful LLM call)",
            "trace": ["validate_request", "local_search_plan"]}


def retrieve(state: State) -> dict:
    products = catalog_search.invoke({"category": state["category"], "budget": float(state["budget"]),
                                      "keywords": state["keywords"], "ranking": state["ranking"]})
    return {"products": products, "trace": state["trace"] + ["catalog_search (LangChain tool)"]}


def rank(state: State) -> dict:
    def price(p):
        value = p.get("discountPrice")
        return Decimal(str(p["price"] if value is None else value))
    eligible = [p for p in state["products"] if p["stock"] > 0 and 0 <= price(p) <= state["budget"]]
    if state.get("ranking") == "rating":
        key = lambda p: (-Decimal(str(p.get("rating", 0))), price(p), p["id"])
    else:
        key = lambda p: (price(p), p["name"], p["id"])
    ranked = sorted(eligible, key=key)[:5]
    return {"products": [{"id": p["id"], "slug": p["slug"], "name": p["name"], "price": float(price(p)),
                           "stock": p["stock"], "rating": p.get("rating", 0), "brand": p.get("brand", "")}
                         for p in ranked],
            "trace": state["trace"] + ["validate_budget_and_rank"]}


def compare(state: State) -> dict:
    products = state["products"]
    cheapest = min(products, key=lambda p: p["price"]) if products else None
    return {"summary": {"returned": len(products), "ranking": state["ranking"], "keywords": state["keywords"],
                       "lowestPrice": cheapest["price"] if cheapest else None,
                       "budgetRemainingOnLowest": float(state["budget"] - Decimal(str(cheapest["price"]))) if cheapest else None},
            "trace": state["trace"] + ["compare_verified_products"]}


builder = StateGraph(State)
for node, action in [("plan", plan), ("retrieve", retrieve), ("rank", rank), ("compare", compare)]:
    builder.add_node(node, action)
builder.add_edge(START, "plan")
builder.add_edge("plan", "retrieve")
builder.add_edge("retrieve", "rank")
builder.add_edge("rank", "compare")
builder.add_edge("compare", END)
graph = builder.compile()

app = FastAPI()


@app.get("/health")
def health():
    return {"status": "ok", "llmConfigured": bool(os.getenv("GEMINI_API_KEY"))}


@app.post("/shortlist")
def shortlist(request: Request):
    if request.category not in CATEGORIES:
        raise HTTPException(400, "Unknown category")
    try:
        result = graph.invoke({"category": request.category, "budget": request.budget, "preference": request.preference})
        return {key: result[key] for key in ("products", "trace", "mode", "summary")}
    except (httpx.HTTPError, KeyError, ValueError):
        raise HTTPException(503, "Catalog service unavailable")
