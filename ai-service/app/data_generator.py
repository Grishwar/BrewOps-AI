
import csv
import random
from datetime import date, timedelta
from pathlib import Path


def generate_branch_sales(
    branch_id: int,
    branch_name: str,
    start_date: date,
    days: int = 90,
    seed: int = 42,
):
    if days < 30 or days > 365:
        raise ValueError("Days must be between 30 and 365.")

    rng = random.Random(seed + branch_id)
    records = []

    branch_settings = {
        1: {"base_orders": 32, "average_order": 180},
        2: {"base_orders": 24, "average_order": 160},
    }

    settings = branch_settings.get(
        branch_id,
        {"base_orders": 25, "average_order": 170},
    )

    for day_index in range(days):
        current_date = start_date + timedelta(days=day_index)
        weekday = current_date.weekday()

        weekend_factor = 1.30 if weekday >= 5 else 1.0
        trend_factor = 1 + (day_index * 0.0015)

        # Weekly demand variation.
        weekday_factor = {
            0: 0.90,
            1: 0.92,
            2: 0.95,
            3: 1.00,
            4: 1.08,
            5: 1.20,
            6: 1.15,
        }[weekday]

        expected_orders = (
            settings["base_orders"]
            * weekend_factor
            * weekday_factor
            * trend_factor
        )

        order_count = max(
            0,
            round(rng.gauss(expected_orders, expected_orders * 0.12)),
        )

        average_order_value = rng.gauss(
            settings["average_order"],
            18,
        )

        revenue = round(
            order_count * max(50, average_order_value),
            2,
        )

        records.append({
            "date": current_date.isoformat(),
            "branch_id": branch_id,
            "branch_name": branch_name,
            "weekday": weekday,
            "completed_orders": order_count,
            "revenue": revenue,
            "data_source": "SYNTHETIC",
        })

    return records


def generate_dataset():
    start_date = date.today() - timedelta(days=89)

    branches = [
        (1, "BrewOps Chennai T Nagar"),
        (2, "BrewOps Chennai Velachery"),
    ]

    all_records = []

    for branch_id, branch_name in branches:
        all_records.extend(
            generate_branch_sales(
                branch_id,
                branch_name,
                start_date,
                days=90,
            )
        )

    output_dir = Path(__file__).resolve().parent.parent / "data"
    output_dir.mkdir(parents=True, exist_ok=True)

    output_file = output_dir / "synthetic_branch_sales.csv"

    with output_file.open(
        "w",
        newline="",
        encoding="utf-8",
    ) as file:
        writer = csv.DictWriter(
            file,
            fieldnames=all_records[0].keys(),
        )
        writer.writeheader()
        writer.writerows(all_records)

    print(f"Generated {len(all_records)} synthetic records.")
    print(f"Saved dataset to: {output_file}")


if __name__ == "__main__":
    generate_dataset()
