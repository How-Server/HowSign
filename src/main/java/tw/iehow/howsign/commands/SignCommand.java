package tw.iehow.howsign.commands;

import com.gmail.sneakdevs.diamondeconomy.DiamondUtils;
import com.gmail.sneakdevs.diamondeconomy.sql.DatabaseManager;
import com.gmail.sneakdevs.diamondeconomy.sql.TransactionType;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import tw.iehow.howsign.Config;
import tw.iehow.howsign.HowSign;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.UUID;

public class SignCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("sign").executes(context -> sign(context.getSource()))
                    .then(Commands.literal("remind").executes(context -> remind(context.getSource()))));
    }

    private static int sign(CommandSourceStack source) {
        if (source.getPlayer() != null) {
            UUID playerUUID = source.getPlayer().getUUID();
            String playerID = source.getPlayer().getName().getString();
            long currentTime = System.currentTimeMillis();
            LocalDate currentDate = LocalDate.now();

            try (Connection connection = HowSign.getConnection()) {
                PreparedStatement selectStatement = connection.prepareStatement("SELECT last_sign_time, sign_count, last_sign_date, daily_sign_count FROM sign_data WHERE uuid = ?");
                selectStatement.setString(1, playerUUID.toString());
                ResultSet resultSet = selectStatement.executeQuery();

                int signCount = 0;
                int dailySignCount = 0;
                String lastSignDate;

                if (resultSet.next()) {
                    long lastSignTime = resultSet.getLong("last_sign_time");
                    signCount = resultSet.getInt("sign_count");
                    lastSignDate = resultSet.getString("last_sign_date");
                    dailySignCount = resultSet.getInt("daily_sign_count");
                    long pastTime = currentTime - lastSignTime;

                    if (!lastSignDate.equals(currentDate.toString())) {
                        dailySignCount = 0;
                    }

                    if (pastTime < Config.SIGN_INTERVAL) {
                        source.sendSystemMessage(Component.literal("❌ " + ((Config.SIGN_INTERVAL - pastTime) / 60000) + " 分鐘後才可以簽到").withStyle(ChatFormatting.RED));
                        return 1;
                    }
                }

                if (dailySignCount >= Config.MAX_DAILY_SIGNS) {
                    source.sendSystemMessage(Component.literal("❌ 今天的簽到已達到上限 " + Config.MAX_DAILY_SIGNS + " 次").withStyle(ChatFormatting.RED));
                    return 1;
                }

                if (source.getPlayer().experienceLevel < Config.REQUIRED_EXPERIENCE_LEVEL) {
                    source.sendSystemMessage(Component.literal("❌ 你需要 " + Config.REQUIRED_EXPERIENCE_LEVEL + " 等才能完成簽到").withStyle(ChatFormatting.RED));
                    return 1;
                }

                source.getPlayer().giveExperienceLevels(-Config.REQUIRED_EXPERIENCE_LEVEL);

                signCount++;
                dailySignCount++;

                PreparedStatement updateStatement = connection.prepareStatement("REPLACE INTO sign_data (uuid, last_sign_time, sign_count, player_id, last_sign_date, daily_sign_count) VALUES (?, ?, ?, ?, ?, ?)");
                updateStatement.setString(1, playerUUID.toString());
                updateStatement.setLong(2, currentTime);
                updateStatement.setInt(3, signCount);
                updateStatement.setString(4, playerID);
                updateStatement.setString(5, currentDate.toString());
                updateStatement.setInt(6, dailySignCount);
                updateStatement.executeUpdate();

                DatabaseManager dm = DiamondUtils.getDatabaseManager();
                dm.changeBalance(String.valueOf(playerUUID), TransactionType.INCOME, Config.SIGN_REWARD, "簽到獎勵");
                source.sendSystemMessage(Component.literal("✅ 簽到成功，已扣除三等經驗！" + Config.SIGN_REWARD + " How已存入銀行").withStyle(ChatFormatting.GREEN));
            } catch (SQLException e) {
                source.sendSystemMessage(Component.literal("❌ 簽到異常，請聯繫管理員").withStyle(ChatFormatting.RED));
                return 1;
            }
            return 1;
        }
        return 0;
    }

    private static int remind(CommandSourceStack source) {
        if (source.getPlayer() != null) {
            UUID playerUUID = source.getPlayer().getUUID();
            boolean remindEnabled = true;

            try (Connection connection = HowSign.getConnection()) {
                PreparedStatement selectStatement = connection.prepareStatement("SELECT remind_enabled FROM sign_data WHERE uuid = ?");
                selectStatement.setString(1, playerUUID.toString());
                ResultSet resultSet = selectStatement.executeQuery();

                if (resultSet.next()) {
                    remindEnabled = resultSet.getInt("remind_enabled") == 1;
                }

                int newRemindSetting = remindEnabled ? 0 : 1;
                PreparedStatement updateStatement = connection.prepareStatement("UPDATE sign_data SET remind_enabled = ? WHERE uuid = ?");
                updateStatement.setInt(1, newRemindSetting);
                updateStatement.setString(2, playerUUID.toString());
                updateStatement.executeUpdate();

                source.sendSystemMessage(Component.literal("提醒功能已" + (newRemindSetting == 1 ? "開啟" : "關閉")).withStyle(ChatFormatting.YELLOW));
            } catch (SQLException e) {
                source.sendFailure(Component.literal("❌ 無法更新提醒設置，請聯繫管理員").withStyle(ChatFormatting.RED));
                return 1;
            }
        }
        return 0;
    }
}