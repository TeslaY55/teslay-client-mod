package tr.teslay.mod.core;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A line of the chat in the colours it has in the game, cut into rows. */
final class Said {
    static final class Piece {
        final String text;
        final int color;
        /** 1 bold, 2 italic, 4 underlined, 8 struck through. */
        final int form;

        Piece(String text, int color, int form) {
            this.text = text;
            this.color = color;
            this.form = form;
        }

        boolean is(int bit) {
            return (this.form & bit) != 0;
        }
    }

    /** An older client leaves out the brackets and the seconds. */
    private static final Pattern CLOCK = Pattern.compile("\\[?(\\d\\d:\\d\\d(?::\\d\\d)?)\\]? ");

    /** The time in front of the line, or empty. */
    final String clock;
    private final int body;
    private final StringBuilder text = new StringBuilder();
    private final List<Piece> looks = new ArrayList<>();
    /** The look of every letter of the text. */
    private int[] of = new int[64];

    /** {@code look}: RRGGBB, the form, how many letters, ";" and so on; what it does not cover has the plain color. */
    Said(String line, String look, int plain) {
        Matcher time = CLOCK.matcher(line);
        boolean timed = time.lookingAt();
        this.clock = timed ? time.group(1) : "";
        this.body = timed ? time.end() : 0;
        int at = 0;
        for (String part : look.split(";")) {
            try {
                int end = Math.min(line.length(), at + Integer.parseInt(part.substring(7)));
                add(line.substring(at, end), 0xFF000000 | Integer.parseInt(part.substring(0, 6), 16), Integer.parseInt(part.substring(6, 7), 16));
                at = end;
            } catch (RuntimeException bad) {
                break;
            }
        }
        add(line.substring(at), plain, 0);
    }

    private void add(String part, int color, int form) {
        this.looks.add(new Piece("", color, form));
        Type type = (form & 1) != 0 ? Type.BOLD : Type.PLAIN;
        String[] rows = part.split("\n", -1);
        for (int i = 0; i < rows.length; i++) {
            String row = (i > 0 ? "\n" : "") + type.clean(rows[i]);
            for (int n = 0; n < row.length(); n++) {
                if (this.text.length() == this.of.length) {
                    this.of = java.util.Arrays.copyOf(this.of, this.of.length * 2);
                }
                this.of[this.text.length()] = this.looks.size() - 1;
                this.text.append(row.charAt(n));
            }
        }
    }

    /** The rows of what was said, without the time. */
    List<List<Piece>> rows(float room, float size) {
        List<List<Piece>> rows = new ArrayList<>();
        int start = this.body;
        int space = -1;
        float wide = 0;
        for (int i = start; i < this.text.length(); ) {
            int letter = this.text.codePointAt(i);
            int next = i + Character.charCount(letter);
            if (letter == '\n') {
                rows.add(row(start, i));
                start = next;
                space = -1;
                wide = 0;
                i = next;
                continue;
            }
            wide += (this.looks.get(this.of[i]).is(1) ? Type.BOLD : Type.PLAIN).width(new String(Character.toChars(letter)), size);
            if (wide > room && i > start) {
                boolean word = space > start && !this.text.substring(start, space).trim().isEmpty();
                rows.add(row(start, word ? space : i));
                start = word ? space + 1 : i;
                space = -1;
                wide = 0;
                i = start;
                continue;
            }
            if (letter == ' ') {
                space = i;
            }
            i = next;
        }
        rows.add(row(start, this.text.length()));
        return rows;
    }

    private List<Piece> row(int from, int to) {
        List<Piece> row = new ArrayList<>();
        for (int i = from; i < to; ) {
            int end = i;
            while (end < to && this.of[end] == this.of[i]) {
                end++;
            }
            Piece look = this.looks.get(this.of[i]);
            row.add(new Piece(this.text.substring(i, end), look.color, look.form));
            i = end;
        }
        return row;
    }
}
