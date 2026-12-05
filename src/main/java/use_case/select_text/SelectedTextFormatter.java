package use_case.select_text;

import entity.TextGlyph;
import java.util.List;

/**
 * Turns a run of glyphs extracted from a PDF into text that pastes cleanly.
 *
 * <ul>
 *   <li>Typographic ligatures (ﬁ, ﬂ, ﬀ, ﬃ, ﬄ) become their separate letters.</li>
 *   <li>Private-use characters (often pieces of large math symbols), zero-width
 *       characters and control characters are dropped.</li>
 *   <li>Lines inside a paragraph are joined with a space. A word hyphenated at the end
 *       of a line ("algo-" then "rithm") is joined without the hyphen.</li>
 *   <li>Paragraph breaks become a newline. Runs of spaces collapse to one.</li>
 * </ul>
 */
public final class SelectedTextFormatter {
  /** First code point of the Unicode private use area. */
  private static final int PRIVATE_USE_START = 0xE000;
  /** Last code point of the Unicode private use area. */
  private static final int PRIVATE_USE_END = 0xF8FF;

  /** How strongly the text pending after the last character is broken. */
  private enum Pending { NONE, SPACE, LINE, PARAGRAPH }

  /**
   * Formats glyphs as plain text.
   *
   * @param glyphs glyphs in reading order
   * @return the cleaned text, without leading or trailing whitespace
   */
  public String format(final List<TextGlyph> glyphs) {
    final StringBuilder out = new StringBuilder();
    Pending pending = Pending.NONE;
    for (TextGlyph glyph : glyphs) {
      switch (glyph.getKind()) {
        case SPACE:
          pending = stronger(pending, Pending.SPACE);
          break;
        case LINE_BREAK:
          pending = stronger(pending, Pending.LINE);
          break;
        case PARAGRAPH_BREAK:
          pending = stronger(pending, Pending.PARAGRAPH);
          break;
        default: {
          final String text = clean(glyph.getText());
          if (text.trim().isEmpty()) {
            if (!text.isEmpty()) {
              pending = stronger(pending, Pending.SPACE);
            }
            break;
          }
          applyPending(out, pending, text);
          out.append(text);
          pending = Pending.NONE;
          break;
        }
      }
    }
    return out.toString();
  }

  /** Writes the separator owed before {@code next}, now that we know what follows. */
  private static void applyPending(
      final StringBuilder out, final Pending pending, final String next) {
    if (out.length() == 0 || pending == Pending.NONE) {
      return;
    }
    if (pending == Pending.PARAGRAPH) {
      out.append('\n');
    } else if (pending == Pending.LINE && endsWithHyphenatedWord(out)
        && Character.isLowerCase(next.codePointAt(0))) {
      out.setLength(out.length() - 1);
    } else {
      out.append(' ');
    }
  }

  private static boolean endsWithHyphenatedWord(final CharSequence text) {
    final int length = text.length();
    return length >= 2
        && text.charAt(length - 1) == '-'
        && Character.isLetter(text.charAt(length - 2));
  }

  private static Pending stronger(final Pending first, final Pending second) {
    return first.compareTo(second) >= 0 ? first : second;
  }

  /**
   * Expands ligatures and removes characters that should never be pasted.
   *
   * @param raw text of one glyph
   * @return the cleaned text, possibly empty
   */
  static String clean(final String raw) {
    final StringBuilder out = new StringBuilder(raw.length() + 2);
    raw.codePoints().forEach(codePoint -> appendClean(out, codePoint));
    return out.toString();
  }

  private static void appendClean(final StringBuilder out, final int codePoint) {
    switch (codePoint) {
      case 0xFB00:
        out.append("ff");
        return;
      case 0xFB01:
        out.append("fi");
        return;
      case 0xFB02:
        out.append("fl");
        return;
      case 0xFB03:
        out.append("ffi");
        return;
      case 0xFB04:
        out.append("ffl");
        return;
      case 0xFB05:
      case 0xFB06:
        out.append("st");
        return;
      case 0x00AD:
        // A soft hyphen only appears where a word was broken across lines.
        out.append('-');
        return;
      case 0x00A0:
        out.append(' ');
        return;
      case 0x200B:
      case 0x200C:
      case 0x200D:
      case 0x2060:
      case 0xFEFF:
        return;
      default:
        break;
    }
    if (codePoint >= PRIVATE_USE_START && codePoint <= PRIVATE_USE_END) {
      return;
    }
    if (Character.isISOControl(codePoint)) {
      return;
    }
    out.appendCodePoint(codePoint);
  }
}
