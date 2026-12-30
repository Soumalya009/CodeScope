import re
from functools import lru_cache
from typing import Annotated

from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel, Field, StringConstraints

MODEL_NAME = "sentence-transformers/all-MiniLM-L6-v2"
router = APIRouter()

Text = Annotated[str, StringConstraints(min_length=1, max_length=2000)]


class SimilarityRequest(BaseModel):
    queries: list[Text] = Field(min_length=1, max_length=200)
    candidates: list[Text] = Field(min_length=1, max_length=1000)


class Match(BaseModel):
    candidate: int
    query: int
    score: float


class SimilarityResponse(BaseModel):
    model: str
    matches: list[Match]


def readable(identifier: str) -> str:
    """Turns 'p.LoginTest#rejectsBadPassword()' into 'login test rejects bad password'."""
    owner, _, member = identifier.partition("#")
    text = f"{owner.split('.')[-1]} {member.split('(')[0]}"
    text = re.sub(r"(?<=[a-z0-9])(?=[A-Z])", " ", text).replace("_", " ")
    return " ".join(text.lower().split())


@lru_cache(maxsize=1)
def _model():
    # Imported here so the service starts quickly and tests need no ML libraries.
    from sentence_transformers import SentenceTransformer

    return SentenceTransformer(MODEL_NAME, device="cpu")


def get_encoder():
    try:
        model = _model()
    except (ImportError, OSError) as error:
        raise HTTPException(503, "The similarity model is not available.") from error
    return lambda texts: model.encode(texts, normalize_embeddings=True, batch_size=32)


@router.post("/similarity")
def similarity(request: SimilarityRequest, encode=Depends(get_encoder)) -> SimilarityResponse:
    """For each candidate, finds the most similar query (cosine similarity)."""
    queries = encode([readable(q) for q in request.queries])
    candidates = encode([readable(c) for c in request.candidates])
    matches = []
    for index, candidate in enumerate(candidates):
        scores = [float(sum(a * b for a, b in zip(candidate, query))) for query in queries]
        best = max(range(len(scores)), key=scores.__getitem__)
        matches.append(Match(candidate=index, query=best, score=round(scores[best], 4)))
    return SimilarityResponse(model=MODEL_NAME, matches=matches)
