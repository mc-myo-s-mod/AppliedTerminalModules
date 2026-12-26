package me.myogoo.appliedterminalmodules.menu;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import me.myogoo.appliedterminalmodules.menu.RecipeFillPlan.Addition;
import me.myogoo.appliedterminalmodules.menu.RecipeFillPlan.Input;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RecipeFillPlanTest {
    private static Input<String> empty(int slot, String... keys) {
        var options = new LinkedHashMap<String, Integer>();
        for (String key : keys) options.put(key, 64);
        return new Input<>(slot, 0, options);
    }

    @Test
    void reassignsOverlappingIngredientsToLeaveTheOnlyOakForTheLastSlot() {
        var inputs = List.of(empty(0, "oak", "birch"), empty(1, "birch", "spruce"), empty(2, "oak"));
        var plan = new RecipeFillPlan<>(inputs, Map.of("oak", 5, "birch", 5, "spruce", 5));
        assertEquals(List.of(new Addition<>(0, "birch", 5), new Addition<>(1, "spruce", 5),
                new Addition<>(2, "oak", 5)), plan.maximum());
    }

    @Test
    void cannotMixExactVariantsWithinOneSlot() {
        var plan = new RecipeFillPlan<>(List.of(empty(4, "oak", "birch")), Map.of("oak", 12, "birch", 13));
        assertEquals(List.of(new Addition<>(4, "birch", 13)), plan.maximum());
    }

    @Test
    void reservesMatchingStacksBeforeDistributingTheRest() {
        var inputs = List.of(empty(0, "oak", "birch"), new Input<>(3, 2, Map.of("oak", 64)), empty(4, "oak"));
        var plan = new RecipeFillPlan<>(inputs, Map.of("oak", 9, "birch", 6));
        assertEquals(List.of(new Addition<>(0, "birch", 5), new Addition<>(3, "oak", 3),
                new Addition<>(4, "oak", 5)), plan.maximum());
    }

    @Test
    void respectsVariantStackLimitsAndAlreadyFullSlots() {
        var inputs = List.of(new Input<>(0, 16, Map.of("pearl", 16)),
                new Input<>(1, 0, Map.of("pearl", 16, "sword", 1)));
        var plan = new RecipeFillPlan<>(inputs, Map.of("pearl", 32, "sword", 6));
        assertEquals(List.of(new Addition<>(1, "pearl", 16)), plan.maximum());
    }

    @Test
    void reroutesAnAvailableNetworkOptionToSavePowerForALaterSlot() {
        var inputs = List.of(empty(0, "oak", "birch"), empty(1, "oak"), empty(2, "stick"));
        var stock = Map.of("oak", 20, "birch", 4, "stick", 15);
        var local = Map.of("oak", 4, "birch", 4);
        var plan = new RecipeFillPlan<>(inputs, stock, local, 4);
        assertEquals(List.of(new Addition<>(0, "birch", 4), new Addition<>(1, "oak", 4),
                new Addition<>(2, "stick", 4)), plan.maximum());
    }

    @Test
    void missingIngredientsCannotProduceAMaximumPlan() {
        var plan = new RecipeFillPlan<>(List.of(empty(0, "oak"), empty(1)), Map.of("oak", 64));
        assertEquals(List.of(), plan.maximum());
    }
}
