/**
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU General Public License
 * as published by the Free Software Foundation; either version 3
 * of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301, USA.
 *
 */

package tntrun.datahandler;

import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import tntrun.TNTRun;

public class GameLogs {

	private final TNTRun plugin;
	private final File file;
	private final DateTimeFormatter formatter = DateTimeFormatter.ISO_OFFSET_DATE_TIME.withZone(ZoneId.systemDefault());

	public GameLogs(TNTRun plugin) {
		this.plugin = plugin;
		file = new File(plugin.getDataFolder(), "game-logs.yml");
	}

	public synchronized void logGame(GameLogEntry entry) {
		if (!plugin.getConfig().getBoolean("gamelogs.enabled", true)) {
			return;
		}
		FileConfiguration config = YamlConfiguration.loadConfiguration(file);
		int id = config.getInt("next-id", 1);
		String path = "games." + id;

		config.set(path + ".arena", entry.arenaName());
		config.set(path + ".startedAt", format(entry.startedAt()));
		config.set(path + ".endedAt", format(entry.endedAt()));
		config.set(path + ".durationSeconds", Math.max(0, (entry.endedAt() - entry.startedAt()) / 1000));
		config.set(path + ".endReason", entry.endReason());
		config.set(path + ".startingPlayerCount", entry.playersAtStart().size());
		config.set(path + ".playersAtStart", entry.playersAtStart());
		config.set(path + ".playersAtEnd", entry.playersAtEnd());
		config.set(path + ".spectatorsAtEnd", entry.spectatorsAtEnd());
		config.set(path + ".lostPlayers", entry.lostPlayers());

		entry.placements().entrySet().stream()
			.sorted(Map.Entry.comparingByKey())
			.forEach(e -> config.set(path + ".placements." + e.getKey(), e.getValue()));

		config.set("next-id", id + 1);
		save(config);

		if (plugin.getConfig().getBoolean("gamelogs.logtoconsole", false)) {
			plugin.getLogger().info("Game log #" + id + " saved for arena " + entry.arenaName());
		}
	}

	private String format(long time) {
		return formatter.format(Instant.ofEpochMilli(time));
	}

	private void save(FileConfiguration config) {
		try {
			config.save(file);
		} catch (IOException e) {
			plugin.getLogger().warning("Could not save game logs: " + e.getMessage());
		}
	}

	public static record GameLogEntry(
		String arenaName,
		long startedAt,
		long endedAt,
		String endReason,
		List<String> playersAtStart,
		List<String> playersAtEnd,
		List<String> spectatorsAtEnd,
		Map<Integer, String> placements,
		int lostPlayers
	) {
	}
}
