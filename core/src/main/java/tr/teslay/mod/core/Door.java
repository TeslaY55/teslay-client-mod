package tr.teslay.mod.core;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/** A server on this computer for one join: the game connects to it like to any server and is taken to the bot over the main server. */
final class Door {
    private static final int OPEN_FOR = 60000;

    final Bot bot;

    private Door(Bot bot) {
        this.bot = bot;
    }

    /** The port the game joins. It takes one player and is gone after a minute. */
    static int open(Hub hub, Bot bot) throws IOException {
        Door self = new Door(bot);
        JsonObject hello = hub.play(bot);
        InetAddress here = InetAddress.getByAddress(new byte[] {127, 0, 0, 1});
        ServerSocket door = new ServerSocket();
        door.bind(new InetSocketAddress(here, 0), 4);
        door.setSoTimeout(OPEN_FOR);
        Thread thread = new Thread(() -> {
            try (ServerSocket waiting = door) {
                boolean entered = false;
                while (!entered) {
                    Socket game = waiting.accept();
                    try {
                        entered = self.greet(game, waiting, hello);
                    } catch (IOException | RuntimeException error) {
                        entered = false;
                    } finally {
                        game.close();
                    }
                }
            } catch (IOException over) {
                // nobody came
            }
            hub.later(() -> hub.left(self));
        }, "TeslaY door");
        thread.setDaemon(true);
        thread.start();
        hub.entered(self);
        return door.getLocalPort();
    }

    private boolean greet(Socket game, ServerSocket door, JsonObject hello) throws IOException {
        game.setTcpNoDelay(true);
        game.setSoTimeout(15000);
        DataInputStream in = new DataInputStream(game.getInputStream());
        byte[] shake = packet(in);
        if (shake[shake.length - 1] == 1) {
            packet(in);
            write(game.getOutputStream(), 0, string("{\"version\":{\"name\":\"" + this.bot.version.replaceAll("[^0-9A-Za-z. -]", "") + "\",\"protocol\":" + this.bot.protocol
                + "},\"players\":{\"max\":1,\"online\":0},\"description\":{\"text\":\"TeslaY\"}}"));
            byte[] ping = packet(in);
            write(game.getOutputStream(), 1, java.util.Arrays.copyOfRange(ping, 1, ping.length));
            return false;
        }
        door.close();
        byte[] login = packet(in);
        try (Socket8 link = new Socket8(Hub.address())) {
            link.text(hello.toString());
            Socket8.Message answer = link.next();
            JsonObject said = answer == null ? new JsonObject() : new JsonParser().parse(answer.text()).getAsJsonObject();
            if (!"open".equals(Bot.text(said, "t"))) {
                refuse(game, Bot.text(said, "reason"));
                return true;
            }
            game.setSoTimeout(0);
            ByteArrayOutputStream first = new ByteArrayOutputStream();
            frame(first, shake);
            frame(first, login);
            link.binary(first.toByteArray(), first.size());
            Thread up = new Thread(() -> {
                try {
                    InputStream from = game.getInputStream();
                    byte[] piece = new byte[1 << 14];
                    for (int size = from.read(piece); size >= 0; size = from.read(piece)) {
                        link.binary(piece, size);
                    }
                } catch (IOException over) {
                    // one side left
                }
                link.close();
            }, "TeslaY up");
            up.setDaemon(true);
            up.start();
            OutputStream out = game.getOutputStream();
            for (Socket8.Message message = link.next(); message != null; message = link.next()) {
                if (message.binary) {
                    out.write(message.bytes);
                }
            }
        } catch (IOException error) {
            refuse(game, "offline");
        }
        return true;
    }

    private static void refuse(Socket game, String reason) throws IOException {
        JsonObject text = new JsonObject();
        text.addProperty("text", Texts.reason(reason));
        write(game.getOutputStream(), 0, string(text.toString()));
    }

    private static byte[] packet(DataInputStream in) throws IOException {
        int length = 0;
        for (int shift = 0; ; shift += 7) {
            int part = in.readUnsignedByte();
            length |= (part & 0x7F) << shift;
            if ((part & 0x80) == 0) {
                break;
            }
            if (shift >= 14) {
                throw new IOException("packet too long");
            }
        }
        if (length < 1 || length > 32768) {
            throw new IOException("packet too long");
        }
        byte[] body = new byte[length];
        in.readFully(body);
        return body;
    }

    private static void varint(ByteArrayOutputStream out, int value) {
        int left = value;
        while ((left & ~0x7F) != 0) {
            out.write(left & 0x7F | 0x80);
            left >>>= 7;
        }
        out.write(left);
    }

    private static byte[] string(String text) {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        varint(out, bytes.length);
        out.write(bytes, 0, bytes.length);
        return out.toByteArray();
    }

    private static void frame(ByteArrayOutputStream out, byte[] packet) {
        varint(out, packet.length);
        out.write(packet, 0, packet.length);
    }

    private static void write(OutputStream out, int id, byte[] body) throws IOException {
        ByteArrayOutputStream packet = new ByteArrayOutputStream();
        packet.write(id);
        packet.write(body, 0, body.length);
        ByteArrayOutputStream framed = new ByteArrayOutputStream();
        frame(framed, packet.toByteArray());
        out.write(framed.toByteArray());
        out.flush();
    }
}
