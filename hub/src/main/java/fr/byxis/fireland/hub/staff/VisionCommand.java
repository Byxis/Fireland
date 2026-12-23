package fr.byxis.fireland.hub.staff;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.hub.HubMessage;
import fr.byxis.fireland.hub.HubPermission;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * The /n command: the staff turns their night vision on or off. It has no time limit, which is how it differs from the one
 * of the goggles. It is as strong as theirs, so they never replace it.
 */
public class VisionCommand implements CommandProvider
{
    private static final PotionEffect VISION = new PotionEffect(PotionEffectType.NIGHT_VISION,
            PotionEffect.INFINITE_DURATION, 2, false, false);

    private final CommandSupport m_support;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     */
    public VisionCommand(CommandSupport _support)
    {
        this.m_support = _support;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("n")
                .requires(CommandSupport.requires(HubPermission.STAFF_VISION))
                .executes(context ->
                {
                    m_support.runForPlayer(context, this::toggle);
                    return Command.SINGLE_SUCCESS;
                })
                .build();
    }

    @Override
    public String description()
    {
        return "Turn your night vision on or off";
    }

    @Override
    public List<String> aliases()
    {
        return List.of("nv", "nightv", "nightvision", "vision", "vis");
    }

    private void toggle(Player _player)
    {
        PotionEffect current = _player.getPotionEffect(VISION.getType());
        boolean isOn = current != null && current.isInfinite();
        _player.removePotionEffect(VISION.getType());
        if (!isOn)
        {
            _player.addPotionEffect(VISION);
        }
        m_support.messages().info(_player, isOn ? HubMessage.VISION_OFF : HubMessage.VISION_ON);
    }
}
