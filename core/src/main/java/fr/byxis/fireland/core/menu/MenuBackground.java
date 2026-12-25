package fr.byxis.fireland.core.menu;

import net.kyori.adventure.text.Component;

/**
 * What a player with the resource pack sees behind the buttons of a menu, drawn by the title.
 */
@FunctionalInterface
public interface MenuBackground
{
    /**
     * Write the title that draws the background.
     *
     * @param _title the title of the plain menu
     * @return the title to show
     */
    Component behind(Component _title);
}
