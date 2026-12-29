package tr.teslay.mod.core;

/** Text the user edits: one line, or many. */
final class Field {
    final int longest;
    final boolean many;
    /** Shown as dots. */
    boolean secret;
    String text = "";
    int cursor;
    /** Where the marked part began; the same as the cursor when nothing is marked. */
    int anchor;
    float slide;
    float scroll;
    /** How far it can be scrolled, and the cursor of the last frame. */
    float reach;
    int seen = -1;

    Field(int longest) {
        this(longest, false);
    }

    Field(int longest, boolean many) {
        this.longest = longest;
        this.many = many;
    }

    Field with(String text) {
        set(text);
        return this;
    }

    void set(String text) {
        this.text = text.length() > this.longest ? text.substring(0, this.longest) : text;
        this.cursor = this.text.length();
        this.anchor = this.cursor;
        this.slide = 0;
        this.scroll = 0;
    }

    String value() {
        return this.text.trim();
    }

    int from() {
        return Math.min(this.cursor, this.anchor);
    }

    int to() {
        return Math.max(this.cursor, this.anchor);
    }

    String marked() {
        return this.secret ? "" : this.text.substring(from(), to());
    }

    void put(int at, boolean mark) {
        this.cursor = Math.max(0, Math.min(this.text.length(), at));
        if (!mark) {
            this.anchor = this.cursor;
        }
    }

    void type(String more) {
        StringBuilder clean = new StringBuilder();
        for (char c : more.replace("\r\n", "\n").toCharArray()) {
            if (c >= ' ' && c != 127 && c != '§' || c == '\n' && this.many) {
                clean.append(c);
            } else if (c == '\n' || c == '\t') {
                clean.append(' ');
            }
        }
        replace(clean.toString());
    }

    private void replace(String more) {
        String before = this.text.substring(0, from());
        String after = this.text.substring(to());
        int room = Math.max(0, Math.min(more.length(), this.longest - before.length() - after.length()));
        this.text = before + more.substring(0, room) + after;
        put(before.length() + room, false);
    }

    void key(Key key, boolean shift) {
        switch (key) {
            case BACKSPACE:
            case DELETE:
                if (this.cursor == this.anchor) {
                    put(this.cursor + (key == Key.DELETE ? 1 : -1), true);
                }
                replace("");
                break;
            case LEFT:
                put(this.cursor != this.anchor && !shift ? from() : this.cursor - 1, shift);
                break;
            case RIGHT:
                put(this.cursor != this.anchor && !shift ? to() : this.cursor + 1, shift);
                break;
            case UP:
            case DOWN:
                if (this.many) {
                    upOrDown(key == Key.UP ? -1 : 1, shift);
                }
                break;
            case HOME:
                put(lineStart(this.cursor), shift);
                break;
            case END:
                put(lineEnd(this.cursor), shift);
                break;
            case SELECT_ALL:
                this.anchor = 0;
                this.cursor = this.text.length();
                break;
            default:
                break;
        }
    }

    int lineStart(int at) {
        return this.text.lastIndexOf('\n', at - 1) + 1;
    }

    int lineEnd(int at) {
        int end = this.text.indexOf('\n', at);
        return end < 0 ? this.text.length() : end;
    }

    private void upOrDown(int way, boolean shift) {
        int start = lineStart(this.cursor);
        int column = this.cursor - start;
        int other = way < 0 ? start == 0 ? -1 : lineStart(start - 1) : lineEnd(this.cursor) == this.text.length() ? -1 : lineEnd(this.cursor) + 1;
        put(other < 0 ? way < 0 ? 0 : this.text.length() : Math.min(other + column, lineEnd(other)), shift);
    }
}
