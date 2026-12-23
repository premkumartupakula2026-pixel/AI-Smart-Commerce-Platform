"""Read-only LangGraph workflow using a real LangChain tool and the Spring catalog REST API."""
import os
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


class State(TypedDict, total=False):
    category: str
    budget: Decimal
    products: list
    trace: list[str]


@tool
def catalog_search(category: str, budget: float) -> list:
    """Read up to 50 in-stock products from the named category within the given INR budget."""
    result = httpx.get(f"{CATALOG_URL}/api/products",
                       params={"category": category, "maxPrice": budget, "inStock": "true",
                               "page": 0, "size": 50, "sort": "price", "direction": "asc"},
                       timeout=5.0)
    result.raise_for_status()
    return result.json()["content"]


def plan(state: State) -> dict:
    if state["category"] not in CATEGORIES or not (0 < state["budget"] <= 1000000):
        raise ValueError("Invalid category or budget")
    return {"trace": ["validate_request"]}


def retrieve(state: State) -> dict:
    products = catalog_search.invoke({"category": state["category"], "budget": float(state["budget"])})
    return {"products": products, "trace": state["trace"] + ["catalog_search (LangChain tool)"]}


def rank(state: State) -> dict:
    def price(p):
        value = p.get("discountPrice")
        return Decimal(str(p["price"] if value is None else value))
    eligible = [p for p in state["products"] if p["stock"] > 0 and 0 <= price(p) <= state["budget"]]
    ranked = sorted(eligible, key=lambda p: (price(p), p["name"], p["id"]))[:5]
    return {"products": [{"id": p["id"], "slug": p["slug"], "name": p["name"], "price": float(price(p))}
                         for p in ranked],
            "trace": state["trace"] + ["validate_budget_and_rank"]}


builder = StateGraph(State)
builder.add_node("plan", plan)
builder.add_node("retrieve", retrieve)
builder.add_node("rank", rank)
builder.add_edge(START, "plan")
builder.add_edge("plan", "retrieve")
builder.add_edge("retrieve", "rank")
builder.add_edge("rank", END)
graph = builder.compile()

app = FastAPI()


@app.get("/health")
def health():
    return {"status": "ok"}


@app.post("/shortlist")
def shortlist(request: Request):
    if request.category not in CATEGORIES:
        raise HTTPException(400, "Unknown category")
    try:
        result = graph.invoke({"category": request.category, "budget": request.budget})
        return {"products": result["products"], "trace": result["trace"],
                "mode": "Deterministic LangGraph workflow (no LLM call)"}
    except (httpx.HTTPError, KeyError, ValueError):
        raise HTTPException(503, "Catalog service unavailable")
