package hosting.play.agent.modded.mixin;

import com.mojang.brigadier.CommandDispatcher;
import hosting.play.agent.command.brigadier.BrigadierCommands;
import hosting.play.agent.modded.server.DedicatedTunnel;
import hosting.play.agent.modded.server.VanillaCommandSources;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Registers the /tunnel command on dedicated servers
 * @author santio
 */
@Mixin(Commands.class)
public abstract class CommandsMixin {
    @Shadow @Final private CommandDispatcher<CommandSourceStack> dispatcher;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void playhosting$registerTunnel(Commands.CommandSelection selection, CommandBuildContext context, CallbackInfo ci) {
        if (selection != Commands.CommandSelection.DEDICATED) return;

        this.dispatcher.register(BrigadierCommands.create(DedicatedTunnel.instance().command(), new VanillaCommandSources()));
    }
}
