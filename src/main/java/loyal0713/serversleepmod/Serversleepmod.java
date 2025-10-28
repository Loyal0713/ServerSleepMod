package loyal0713.serversleepmod;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.stat.Stats;
import net.minecraft.world.GameRules;
import net.minecraft.world.level.ServerWorldProperties;

public class Serversleepmod implements ModInitializer {
	public static final String MOD_ID = "serversleepmod";
	private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	private int requiredSleepPercentage = 100;
	private String configFilePath = "config/serversleepmod.cfg";

	@Override
	public void onInitialize() {
		requiredSleepPercentage = readConfigFile();
		ServerTickEvents.END_SERVER_TICK.register(this::checkSleepStatus);

		// Register /serversleep percent [0-100] command
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			dispatcher.register(
				CommandManager.literal("serversleep")
					.requires(source -> source.hasPermissionLevel(2)) // OPs only
					.executes(this::showSleepPercentCommand)
					.then(CommandManager.literal("percent")
						.then(CommandManager.argument("value", IntegerArgumentType.integer(0, 100))
							.executes(this::setSleepPercentCommand)
						)
					)
					.then(CommandManager.literal("reloadConfig")
						.executes(this::reloadConfigCommand)
					)
			);
		});
	}

	private int setSleepPercentCommand(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
		int value = IntegerArgumentType.getInteger(context, "value");
		requiredSleepPercentage = value;
		saveConfigFile(value);
		context.getSource().sendFeedback(Text.of("Sleep percentage set to " + value), false);
		return 1;
	}

	private int showSleepPercentCommand(CommandContext<ServerCommandSource> context) {
		context.getSource().sendFeedback(Text.of("Current sleep percentage: " + requiredSleepPercentage), false);
		return 1;
	}

	private int reloadConfigCommand(CommandContext<ServerCommandSource> context) {
		requiredSleepPercentage = readConfigFile();
		context.getSource().sendFeedback(Text.of("Config reloaded. Sleep percentage is now " + requiredSleepPercentage), false);
		return 1;
	}

	private void checkSleepStatus(MinecraftServer server) {
		List<ServerPlayerEntity> players = server.getOverworld().getPlayers();
		int sleepingPlayers = 0;
		for (ServerPlayerEntity player : players) {
			if(player.getSleepTimer() >= 100) {
				sleepingPlayers++;
			}
		}
		int required = Math.max(1, (int)Math.ceil(players.size() * requiredSleepPercentage / 100.0));
		if (sleepingPlayers >= required) {
			skipNight(server.getOverworld(), players);
		}
	}

	private void skipNight(ServerWorld server, List<ServerPlayerEntity> players) {
		ServerWorldProperties worldProps = (ServerWorldProperties)server.getLevelProperties();

		// set day time/count
		if(server.getGameRules().getBoolean(GameRules.DO_DAYLIGHT_CYCLE)) {
			int numDays = (int)(worldProps.getTimeOfDay() / 24000);
			long newTime = (numDays + 1) * 24000;
			server.setTimeOfDay(newTime);
		}

		// set weather
		if(server.getGameRules().getBoolean(GameRules.DO_WEATHER_CYCLE)) {
			worldProps.setRainTime(0);
            worldProps.setRaining(false);
            worldProps.setThunderTime(0);
            worldProps.setThundering(false);
		}

		// wake up players
		for (ServerPlayerEntity player : players) {
			if (player.isSleeping()) {
				player.resetStat(Stats.CUSTOM.getOrCreateStat(Stats.TIME_SINCE_REST)); // reset phantom timer
				player.wakeUp();
			}
		}
	}

	private int readConfigFile() {
		// Read config file
		try {
			Path path = Paths.get(configFilePath);
			if (Files.exists(path)) {
				String line = Files.readAllLines(path).get(0).trim();
				String[] parts = line.split("=");
				if (parts.length == 2 && parts[0].trim().equals("sleepPercentage")) {
					int sleepPercentage = Integer.parseInt(parts[1].trim());
					return Math.min(100, Math.max(0, sleepPercentage));
				}
			} else {
				createConfigFile();
			}
		} catch (Exception e) {
			LOGGER.error("Error reading config file", e);
			saveConfigFile(requiredSleepPercentage);
		}
		return requiredSleepPercentage;
	}

	private void saveConfigFile(int sleepPercentage) {
		// format: sleepPercentage=value
		try {
			Path path = Paths.get(configFilePath);
			String content = "sleepPercentage=" + sleepPercentage;
			Files.write(path, content.getBytes());
		} catch (Exception e) {
			LOGGER.error("Error saving config file", e);
			createConfigFile();
		}
	}

	private void createConfigFile() {
		try {
			Path path = Paths.get(configFilePath);
			if (!Files.exists(path)) {
				String content = "sleepPercentage=" + requiredSleepPercentage;
				Files.createDirectories(path.getParent());
				Files.write(path, content.getBytes());
			}
		} catch (Exception e) {
			LOGGER.error("Error creating config file", e);
		}
	}
}