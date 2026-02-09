package tw.iehow.howsign.util;

import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import tw.iehow.howsign.Config;
import tw.iehow.howsign.HowSign;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;


public class RemainingTime {
    public static String get(Player player) {
        String playerUUID = player.getUUID().toString();
        long currentTime = System.currentTimeMillis();
        try (Connection connection = HowSign.getConnection()) {
            PreparedStatement selectStatement = connection.prepareStatement("SELECT last_sign_time, remind_enabled, last_sign_date, daily_sign_count FROM sign_data WHERE uuid = ?");
            selectStatement.setString(1, playerUUID);
            ResultSet resultSet = selectStatement.executeQuery();
            if (resultSet.next()) {
                long lastSignTime = resultSet.getLong("last_sign_time");
                int dailySignCount = resultSet.getInt("daily_sign_count");
                long pastTime = currentTime - lastSignTime;
                if (pastTime < Config.SIGN_INTERVAL) {
                    long remainingTime = Config.SIGN_INTERVAL - pastTime;
                    return remainingTime / 60000 + " 分鐘後可以 /sign 簽到獲得貨幣";
                }

                if (dailySignCount >= Config.MAX_DAILY_SIGNS && resultSet.getString("last_sign_date").equals(LocalDate.now().toString())) {
                    return "今天的簽到已達到上限 " + Config.MAX_DAILY_SIGNS + " 次";
                }

                if (player.experienceLevel < Config.REQUIRED_EXPERIENCE_LEVEL) {
                    return "你需要 " + Config.REQUIRED_EXPERIENCE_LEVEL + " 等才能完成簽到";
                }

                if (resultSet.getInt("remind_enabled") == 1) {
                    player.displayClientMessage(Component.literal("立即 /sign 完成簽到獲得貨幣").withStyle(ChatFormatting.GOLD), true);
                }
            }
        } catch (SQLException e) {
        }
        return "立即 /sign 完成簽到獲得貨幣！";
    }
}
