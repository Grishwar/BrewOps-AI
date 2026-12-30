
from datetime import date
from decimal import Decimal
from typing import Literal

from pydantic import BaseModel, Field, ConfigDict


class DailyConsumptionRecord(BaseModel):
    model_config = ConfigDict(extra="forbid")

    branch_id: int = Field(gt=0)
    branch_name: str = Field(min_length=1)
    ingredient_id: int = Field(gt=0)
    ingredient_name: str = Field(min_length=1)
    unit: str = Field(min_length=1)
    consumption_date: date
    quantity: Decimal = Field(ge=0)


class InventoryStockItem(BaseModel):
    model_config = ConfigDict(extra="forbid")

    branch_id: int = Field(gt=0)
    branch_name: str = Field(min_length=1)
    ingredient_id: int = Field(gt=0)
    ingredient_name: str = Field(min_length=1)
    unit: str = Field(min_length=1)
    available_quantity: Decimal = Field(ge=0)
    minimum_stock_level: Decimal = Field(ge=0)


class InventoryOptimizationRequest(BaseModel):
    model_config = ConfigDict(extra="forbid")

    history_days: int = Field(default=30, ge=1, le=365)
    forecast_days: int = Field(default=7, ge=1, le=30)

    consumption_records: list[DailyConsumptionRecord] = Field(
        default_factory=list
    )

    inventory_items: list[InventoryStockItem] = Field(
        default_factory=list
    )

    # True only when the source confirms that every calendar day
    # in the history period is represented, including zero-consumption days.
    daily_coverage_complete: bool = False


class IngredientOptimizationResult(BaseModel):
    branch_id: int
    branch_name: str
    ingredient_id: int
    ingredient_name: str
    unit: str

    available_quantity: Decimal
    minimum_stock_level: Decimal

    recorded_consumption: Decimal
    consumption_days: int
    average_consumption_per_recorded_day: Decimal

    forecast_days: int
    predicted_consumption: Decimal | None

    estimated_days_until_stockout: float | None
    stock_status: Literal[
        "OUT_OF_STOCK",
        "LOW_STOCK",
        "HEALTHY",
        "INSUFFICIENT_DATA"
    ]

    recommended_reorder_quantity: Decimal | None
    data_quality: Literal[
        "SUFFICIENT",
        "SPARSE",
        "NO_HISTORY",
        "INCOMPLETE_COVERAGE"
    ]


class InventoryOptimizationResponse(BaseModel):
    model_name: str
    history_days: int
    forecast_days: int
    daily_coverage_complete: bool
    total_inventory_items: int
    results: list[IngredientOptimizationResult]
    message: str
