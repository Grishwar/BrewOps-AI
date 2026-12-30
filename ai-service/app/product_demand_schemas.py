
from datetime import date
from typing import Literal

from pydantic import BaseModel, ConfigDict, Field


class ProductDemandRecord(BaseModel):
    model_config = ConfigDict(extra="forbid")

    branch_id: int = Field(gt=0)
    branch_name: str = Field(min_length=1)

    product_id: int = Field(gt=0)
    product_name: str = Field(min_length=1)

    demand_date: date
    quantity_sold: int = Field(gt=0)


class ProductDemandForecastRequest(BaseModel):
    model_config = ConfigDict(extra="forbid")

    history_days: int = Field(default=90, ge=1, le=365)
    forecast_days: int = Field(default=7, ge=1, le=30)

    demand_records: list[ProductDemandRecord] = Field(
        default_factory=list
    )


class ProductDemandForecastResult(BaseModel):
    branch_id: int
    branch_name: str

    product_id: int
    product_name: str

    recorded_days: int
    total_quantity_sold: int

    average_quantity_per_recorded_day: float

    forecast_days: int
    predicted_daily_demand: list[float] | None
    predicted_total_demand: float | None

    demand_level: Literal[
        "HIGH",
        "MEDIUM",
        "LOW",
        "INSUFFICIENT_DATA"
    ]

    data_quality: Literal[
        "SUFFICIENT",
        "SPARSE",
        "INSUFFICIENT_DATA"
    ]


class ProductDemandForecastResponse(BaseModel):
    model_name: str

    history_days: int
    forecast_days: int

    total_products: int
    forecasted_products: int
    insufficient_data_products: int

    results: list[ProductDemandForecastResult]

    message: str
