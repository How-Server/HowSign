package tw.iehow.howsign.mixin;

import com.mojang.brigadier.ParseResults;
import net.minecraft.world.entity.Entity;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(net.minecraft.commands.Commands.class)
public abstract class BlockInvalidPlayer {
    @Inject(method = "performCommand", at = @At("HEAD"), cancellable = true)
    public void checkPlayer(ParseResults<CommandSourceStack> parseResults, String command, CallbackInfo ci){
        Entity source = parseResults.getContext().getSource().getEntity();
        if (source instanceof ServerPlayer){
            try {
                boolean expired = ((ServerPlayer) source).getChatSession().hasExpired();
            }catch (Exception e){
                ServerPlayer serverPlayerEntity = (ServerPlayer) source;
                serverPlayerEntity.displayClientMessage(Component.literal("您的驗證公鑰已過期，請重新登入（依然出現本錯誤，請參考下方解決方式）").withStyle(ChatFormatting.YELLOW), false);
                serverPlayerEntity.displayClientMessage(Component.literal("1. 若有安裝 No Chat Reports 模組，請將其移除").withStyle(ChatFormatting.WHITE), false);
                serverPlayerEntity.displayClientMessage(Component.literal("2. 若使用 EasyMC 等非正規來源的帳號，請購買正版帳號").withStyle(ChatFormatting.WHITE), false);
                ci.cancel();
            }
        }
    }
}