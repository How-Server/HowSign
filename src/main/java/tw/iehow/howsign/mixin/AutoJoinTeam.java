package tw.iehow.howsign.mixin;

import net.minecraft.network.Connection;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerList.class)
public class AutoJoinTeam {
    @Inject(method = "placeNewPlayer", at = @At("TAIL"))
    private void joinTeam(Connection connection, ServerPlayer player, CommonListenerCookie clientData, CallbackInfo ci) {
        MinecraftServer server = player.level().getServer();

        Scoreboard scoreboard = server.getScoreboard();
        if (player.permissions().hasPermission(Permissions.COMMANDS_OWNER)) {
            String adminName = "admin";
            PlayerTeam adminTeam = scoreboard.getPlayerTeam(adminName);
            if (adminTeam == null) {
                adminTeam = scoreboard.addPlayerTeam(adminName);
                adminTeam.setDisplayName(Component.nullToEmpty("Admin"));
                adminTeam.setColor(java.util.Optional.of(net.minecraft.world.scores.TeamColor.AQUA));
            }
            scoreboard.addPlayerToTeam(player.getName().getString(), adminTeam);
        } else {
            String playerName = "player";
            PlayerTeam playerTeam = scoreboard.getPlayerTeam(playerName);
            if (playerTeam == null) {
                playerTeam = scoreboard.addPlayerTeam(playerName);
                playerTeam.setDisplayName(Component.literal("Player"));
            }
            scoreboard.addPlayerToTeam(player.getName().getString(), playerTeam);
        }
    }
}
