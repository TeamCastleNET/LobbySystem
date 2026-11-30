package de.zcreeper.lobbysystem.utils;

import com.google.common.io.ByteArrayDataInput;
import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;
import de.zcreeper.lobbysystem.LobbySystem;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.messaging.PluginMessageListener;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class NetworkStatus implements PluginMessageListener {

    private static final String SUBCHANNEL = "GetPlayerServer";

    private static final long TIMEOUT_TICKS = 10L;

    private static final Map<String, String> servers = new ConcurrentHashMap<>();

    private static final List<Request> pending = new ArrayList<>();

    private static final class Request {
        private final Set<String> waiting;
        private final Runnable callback;
        private BukkitTask timeout;
        private boolean done;

        private Request(Set<String> waiting, Runnable callback) {
            this.waiting = waiting;
            this.callback = callback;
        }
    }

    public static void query(Player carrier, Collection<String> names, Runnable callback) {
        Set<String> waiting = new HashSet<>();

        for (String name : names) waiting.add(name.toLowerCase(Locale.ROOT));

        if (waiting.isEmpty()) {
            callback.run();
            return;
        }

        Request request = new Request(waiting, callback);
        pending.add(request);

        for (String name : names) {
            ByteArrayDataOutput out = ByteStreams.newDataOutput();
            out.writeUTF(SUBCHANNEL);
            out.writeUTF(name);

            carrier.sendPluginMessage(LobbySystem.getInstance(), ServerConnector.CHANNEL, out.toByteArray());
        }

        request.timeout = Bukkit.getScheduler().runTaskLater(LobbySystem.getInstance(), () -> {
            for (String name : request.waiting) servers.put(name, "");
            finish(request);
        }, TIMEOUT_TICKS);
    }

    public static String getServer(String name) {
        String server = servers.get(name.toLowerCase(Locale.ROOT));

        return server == null || server.isBlank() ? null : server;
    }

    @Override
    public void onPluginMessageReceived(@NotNull String channel, @NotNull Player player, @NotNull byte[] message) {
        if (!channel.equals(ServerConnector.CHANNEL)) return;

        ByteArrayDataInput in = ByteStreams.newDataInput(message);

        if (!in.readUTF().equals(SUBCHANNEL)) return;

        String name = in.readUTF().toLowerCase(Locale.ROOT);
        String server = in.readUTF();

        servers.put(name, server);

        for (Request request : new ArrayList<>(pending)) {
            if (request.waiting.remove(name) && request.waiting.isEmpty()) finish(request);
        }
    }

    private static void finish(Request request) {
        if (request.done) return;

        request.done = true;
        pending.remove(request);

        if (request.timeout != null) request.timeout.cancel();

        request.callback.run();
    }

}
