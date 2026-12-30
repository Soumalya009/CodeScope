from fastapi import FastAPI

from app.similarity import router

app = FastAPI(title="CodeScope AI Service")
app.include_router(router)


@app.get("/health")
def health() -> dict[str, str]:
    return {"status": "UP"}
