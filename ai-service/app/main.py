from fastapi import FastAPI

app = FastAPI(title="CodeScope AI Service")


@app.get("/health")
def health() -> dict[str, str]:
    return {"status": "UP"}
