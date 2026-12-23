package gtnhqol.visualkeyboard;

/** Added to AbstractWidget: the key row a change or reset button belongs to. */
public interface KeyRowWidget {

    Row visualkeyboard$row();

    void visualkeyboard$setRow(Row row);
}
