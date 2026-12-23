import unittest
from unittest.mock import patch
from decimal import Decimal
from app import graph, rank, model_plan


class WorkflowTests(unittest.TestCase):
    def test_graph_runs_real_nodes(self):
        rows = [{"id": "1", "slug": "test", "name": "Demo", "stock": 1, "price": 999}]
        with patch("app.httpx.get") as http_get:
            http_get.return_value.json.return_value = {"content": rows}
            result = graph.invoke({"category": "electronics", "budget": Decimal("1000")})
        http_get.assert_called_once()
        self.assertEqual(http_get.call_args.kwargs["params"]["maxPrice"], 1000.0)
        self.assertEqual(result["products"][0]["id"], "1")
        self.assertEqual(len(result["trace"]), 5)
        self.assertEqual(result["summary"]["budgetRemainingOnLowest"], 1.0)

    def test_model_selected_plan_is_bounded_by_user_budget(self):
        rows = [{"id": "1", "slug": "a", "name": "A", "rating": 4.9, "stock": 1, "price": 999},
                {"id": "2", "slug": "b", "name": "B", "rating": 5, "stock": 1, "price": 1001}]
        with patch("app.model_plan", return_value=("laptop", "rating")), patch("app.httpx.get") as http_get:
            http_get.return_value.json.return_value = {"content": rows}
            result = graph.invoke({"category": "electronics", "budget": Decimal("1000"), "preference": "best laptop"})
        params = http_get.call_args.kwargs["params"]
        self.assertEqual(params["maxPrice"], 1000)
        self.assertEqual(params["search"], "laptop")
        self.assertEqual([p["id"] for p in result["products"]], ["1"])
        self.assertIn("Gemini", result["mode"])

    def test_gemini_function_call_validated(self):
        with patch.dict("os.environ", {"GEMINI_API_KEY": "test", "GEMINI_MODEL": "test-model"}), patch("app.httpx.post") as post:
            post.return_value.json.return_value = {"candidates": [{"content": {"parts": [{"functionCall": {"name": "plan_catalog_search", "args": {"keywords": "laptop", "ranking": "rating"}}}]}}]}
            self.assertEqual(model_plan("best laptop"), ("laptop", "rating"))
            self.assertEqual(post.call_args.kwargs["headers"]["x-goog-api-key"], "test")
            post.return_value.json.return_value = {"candidates": [{"content": {"parts": [{"functionCall": {"name": "checkout", "args": {}}}]}}]}
            self.assertIsNone(model_plan("buy"))

    def test_rank_uses_discount_and_excludes_invalid_rows(self):
        rows = [{"id": "1", "slug": "one", "name": "One", "stock": 1, "price": 120, "discountPrice": 80},
                {"id": "2", "slug": "two", "name": "Two", "stock": 0, "price": 50},
                {"id": "3", "slug": "three", "name": "Three", "stock": 2, "price": 101}]
        self.assertEqual([p["id"] for p in rank({"products": rows, "budget": Decimal(100), "trace": []})["products"]], ["1"])


if __name__ == "__main__":
    unittest.main()
