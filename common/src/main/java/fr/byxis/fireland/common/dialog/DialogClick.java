package fr.byxis.fireland.common.dialog;

import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.action.DialogActionCallback;
import net.kyori.adventure.text.event.ClickCallback;

/**
 * What the buttons of a window do.
 */
public final class DialogClick
{
    private DialogClick()
    {
    }

    /**
     * Run something at the first click only, so a second click never pays or saves twice.
     *
     * @param _action what the click does
     * @return the action of the button
     */
    public static DialogAction once(Runnable _action)
    {
        return once((response, player) -> _action.run());
    }

    /**
     * Read what the player wrote in the window, at the first click only.
     *
     * @param _action what the click does
     * @return the action of the button
     */
    public static DialogAction once(DialogActionCallback _action)
    {
        return DialogAction.customClick(_action, ClickCallback.Options.builder().uses(1).build());
    }
}
