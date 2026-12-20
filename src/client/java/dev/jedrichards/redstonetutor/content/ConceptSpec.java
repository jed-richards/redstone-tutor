package dev.jedrichards.redstonetutor.content;

/**
 * A handbook entry, loaded from {@code assets/<namespace>/concepts/<id>.json}.
 *
 * @param card   one or two sentences shown on the card when a build first uses the concept
 * @param body   the full handbook explanation
 * @param expand how to grow the idea into something bigger
 */
public record ConceptSpec(String id, String title, int order, String card, String body, String expand) {
}
