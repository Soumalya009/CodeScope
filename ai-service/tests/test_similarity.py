from fastapi.testclient import TestClient

from app.main import app
from app.similarity import get_encoder, readable

client = TestClient(app)


def fake_encoder():
    # A stand-in for the real model: one direction for "login", another for everything else.
    return lambda texts: [[1.0, 0.0] if "login" in t else [0.0, 1.0] for t in texts]


def test_readable_names():
    assert readable("p.LoginTest#rejectsBadPassword()") == "login test rejects bad password"


def test_picks_the_closest_query():
    app.dependency_overrides[get_encoder] = fake_encoder
    try:
        response = client.post("/similarity", json={
            "queries": ["p.Cart#total()", "p.Auth#login(String)"],
            "candidates": ["p.LoginTest#works()"],
        })
    finally:
        app.dependency_overrides.clear()

    assert response.status_code == 200
    assert response.json()["matches"] == [{"candidate": 0, "query": 1, "score": 1.0}]


def test_rejects_empty_input():
    app.dependency_overrides[get_encoder] = fake_encoder
    try:
        response = client.post("/similarity", json={"queries": [], "candidates": []})
    finally:
        app.dependency_overrides.clear()

    assert response.status_code == 422
