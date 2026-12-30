package com.brewops.backend.service;

import java.math.BigDecimal;
import java.util.List;

public final class RecipeCatalogDefinitions {

    private RecipeCatalogDefinitions() {
    }

    public record IngredientQuantity(
            String ingredientCode,
            BigDecimal quantity
    ) {
    }

    public record RecipeDefinition(
            String productCode,
            String instructions,
            List<IngredientQuantity> ingredients
    ) {
    }

    private static IngredientQuantity ingredient(
            String code,
            String quantity
    ) {
        return new IngredientQuantity(
                code,
                new BigDecimal(quantity)
        );
    }

    public static final List<RecipeDefinition> RECIPES = List.of(

        new RecipeDefinition(
            "COF003",
            "Extract espresso using coffee beans and water. Steam the milk until smooth and creamy. Pour the espresso into a serving cup and add steamed milk. Serve hot.",
            List.of(
                ingredient("ING001", "18"),
                ingredient("ING002", "180"),
                ingredient("ING003", "30")
            )
        ),

        new RecipeDefinition(
            "BEV001",
            "Prepare coffee using coffee beans. Allow it to cool. Blend with chilled milk, ice and sugar syrup until smooth. Serve immediately.",
            List.of(
                ingredient("ING001", "18"),
                ingredient("ING002", "150"),
                ingredient("ING011", "120"),
                ingredient("ING012", "20")
            )
        ),

        new RecipeDefinition(
            "COF005",
            "Extract espresso. Mix cocoa powder and chocolate syrup into the espresso. Add steamed milk and stir until smooth. Serve hot.",
            List.of(
                ingredient("ING001", "18"),
                ingredient("ING002", "150"),
                ingredient("ING008", "15"),
                ingredient("ING013", "20")
            )
        ),

        new RecipeDefinition(
            "DES001",
            "Mix flour, cocoa powder and sugar. Add melted butter and beaten egg. Fold in chocolate. Transfer to a baking mould and bake until set. Cool before serving.",
            List.of(
                ingredient("ING009", "30"),
                ingredient("ING008", "15"),
                ingredient("ING014", "30"),
                ingredient("ING006", "20"),
                ingredient("ING004", "30"),
                ingredient("ING010", "0.5")
            )
        ),

        new RecipeDefinition(
            "FD001",
            "Spread butter on bread slices. Layer tomato, cucumber, lettuce and cheese. Assemble the sandwich and serve fresh.",
            List.of(
                ingredient("ING005", "100"),
                ingredient("ING006", "10"),
                ingredient("ING015", "25"),
                ingredient("ING016", "25"),
                ingredient("ING017", "15"),
                ingredient("ING018", "20")
            )
        ),

        new RecipeDefinition(
            "BEV002",
            "Prepare coffee and allow it to cool. Blend with milk, ice and caramel syrup until thick and smooth. Serve chilled.",
            List.of(
                ingredient("ING001", "18"),
                ingredient("ING002", "150"),
                ingredient("ING011", "120"),
                ingredient("ING019", "30")
            )
        ),

        new RecipeDefinition(
            "BEV003",
            "Extract espresso using coffee beans and water. Fill a serving glass with ice and chilled milk. Pour the espresso over the milk and serve immediately.",
            List.of(
                ingredient("ING001", "18"),
                ingredient("ING003", "30"),
                ingredient("ING002", "150"),
                ingredient("ING011", "120")
            )
        ),

        new RecipeDefinition(
            "DES003",
            "Mix flour, baking powder and sugar. Add melted butter, beaten egg, milk and vanilla extract. Fold in blueberries. Transfer to a muffin mould and bake until cooked. Cool before serving.",
            List.of(
                ingredient("ING009", "60"),
                ingredient("ING006", "20"),
                ingredient("ING004", "30"),
                ingredient("ING010", "0.5"),
                ingredient("ING002", "30"),
                ingredient("ING020", "25"),
                ingredient("ING021", "2"),
                ingredient("ING022", "1")
            )
        )
    );
}