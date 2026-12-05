from typing import Any
from fastapi import FastAPI
from pydantic import BaseModel, Field

app = FastAPI(title="fraud-detection-service", version="2.0.0")
SERVICE = "fraud-detection-service"

class Command(BaseModel):
    entity_id: str
    payload: dict[str, Any] = Field(default_factory=dict)

@app.get("/health")
def health():
    return {"service": SERVICE, "status": "UP"}

@app.get("/api/v1/fraud-detection/{entity_id}")
def get_entity(entity_id: str):
    return {"service": SERVICE, "id": entity_id, "status": "FOUND"}

@app.post("/api/v1/fraud-detection")
def execute(command: Command):
    data = command.payload
    amount = max(0.0, float(data.get("amount", 0)))
    account_age = max(0, int(data.get("accountAgeDays", 0)))
    failed_payments = max(0, int(data.get("failedPayments", 0)))
    mismatch = bool(data.get("billingShippingMismatch", False))

    score = 5
    reasons: list[str] = []
    if amount >= 50000:
        score += 30; reasons.append("HIGH_ORDER_VALUE")
    elif amount >= 20000:
        score += 15; reasons.append("ELEVATED_ORDER_VALUE")
    if account_age < 7:
        score += 25; reasons.append("NEW_ACCOUNT")
    elif account_age < 30:
        score += 10; reasons.append("RECENTLY_CREATED_ACCOUNT")
    if failed_payments >= 3:
        score += 25; reasons.append("MULTIPLE_FAILED_PAYMENTS")
    elif failed_payments > 0:
        score += 10; reasons.append("PREVIOUS_FAILED_PAYMENT")
    if mismatch:
        score += 20; reasons.append("BILLING_SHIPPING_MISMATCH")

    score = min(score, 100)
    if score >= 70:
        level, decision = "HIGH", "BLOCK"
    elif score >= 35:
        level, decision = "MEDIUM", "REVIEW"
    else:
        level, decision = "LOW", "APPROVE"

    return {
        "service": SERVICE,
        "entityId": command.entity_id,
        "riskScore": score,
        "riskLevel": level,
        "decision": decision,
        "reasons": reasons or ["NO_SIGNIFICANT_RISK_SIGNAL"],
        "modelVersion": "rules-v2",
    }
