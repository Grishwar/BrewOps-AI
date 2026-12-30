
from datetime import date
from decimal import Decimal
from typing import Literal

from pydantic import BaseModel, ConfigDict, Field


class DailySalesRecord(BaseModel):
    model_config = ConfigDict(extra="forbid")

    date: date
    revenue: Decimal = Field(ge=0)


class SalesAnomalyRequest(BaseModel):
    model_config = ConfigDict(extra="forbid")

    history_days: int = Field(default=90, ge=1, le=365)

    sales_records: list[DailySalesRecord] = Field(
        default_factory=list
    )


class SalesAnomalyResult(BaseModel):
    date: date
    revenue: Decimal
    anomaly_score: float
    is_anomaly: bool
    anomaly_type: Literal[
        "HIGH_REVENUE",
        "LOW_REVENUE",
        "NORMAL"
    ]


class SalesAnomalyResponse(BaseModel):
    model_name: str
    history_days: int
    total_observations: int
    total_anomalies: int

    data_quality: Literal[
        "SUFFICIENT",
        "INSUFFICIENT_DATA"
    ]

    results: list[SalesAnomalyResult]
    message: str
