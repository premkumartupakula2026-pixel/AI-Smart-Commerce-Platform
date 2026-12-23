import unittest
from unittest.mock import patch
from decimal import Decimal
from app import graph, rank


class WorkflowTests(unittest.TestCase):
    def test_graph_runs_real_nodes(self):
        rows = [{"id": "1", "slug": "test", "name": "Demo", "stock": 1, "price": 999}]
        with patch("app.httpx.get") as http_get:
            http_get.return_value.json.return_value = {"content": rows}
            result = graph.invoke({"category": "electronics", "budget": Decimal("1000")})
        http_get.assert_called_once()
        self.assertEqual(http_get.call_args.kwargs["params"]["maxPrice"], 1000.0)
        self.assertEqual(result["products"][0]["id"], "1")
        self.assertEqual(len(result["trace"]), 3)

    def test_rank_uses_discount_and_excludes_invalid_rows(self):
        rows = [{"id": "1", "slug": "one", "name": "One", "stock": 1, "price": 120, "discountPrice": 80},
                {"id": "2", "slug": "two", "name": "Two", "stock": 0, "price": 50},
                {"id": "3", "slug": "three", "name": "Three", "stock": 2, "price": 101}]
        self.assertEqual([p["id"] for p in rank({"products": rows, "budget": Decimal(100), "trace": []})["products"]], ["1"])


if __name__ == "__main__":
    unittest.main()
