package use_case.select_text;

import static org.junit.jupiter.api.Assertions.assertEquals;

import entity.TextGlyph;
import entity.TextGlyph.Kind;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class SelectedTextFormatterTest {
  private final SelectedTextFormatter formatter = new SelectedTextFormatter();

  /**
   * Builds glyphs from a compact notation: each character becomes a glyph, except
   * '_' (space), '|' (line break) and '#' (paragraph break).
   */
  private static List<TextGlyph> glyphs(final String spec) {
    final List<TextGlyph> result = new ArrayList<>();
    spec.codePoints().forEach(codePoint -> {
      switch (codePoint) {
        case '_':
          result.add(TextGlyph.separator(Kind.SPACE));
          break;
        case '|':
          result.add(TextGlyph.separator(Kind.LINE_BREAK));
          break;
        case '#':
          result.add(TextGlyph.separator(Kind.PARAGRAPH_BREAK));
          break;
        default:
          result.add(TextGlyph.character(new String(Character.toChars(codePoint)), 0, 0, 0, 0));
          break;
      }
    });
    return result;
  }

  @Test
  void joinsWordsAndLinesWithSingleSpaces() {
    assertEquals("Let G be a group.", formatter.format(glyphs("Let_G_be|a__group.")));
  }

  @Test
  void removesHyphenWhenWordContinuesOnNextLine() {
    assertEquals("an algorithm runs", formatter.format(glyphs("an_algo-|rithm_runs")));
  }

  @Test
  void keepsHyphenBeforeCapitalOrNumber() {
    assertEquals("Cauchy- Schwarz", formatter.format(glyphs("Cauchy-|Schwarz")));
    assertEquals("pages 3- 4", formatter.format(glyphs("pages_3-|4")));
  }

  @Test
  void paragraphBreakBecomesNewline() {
    assertEquals("Proof.\nTheorem 2.", formatter.format(glyphs("Proof.|#Theorem_2.")));
  }

  @Test
  void expandsLigatures() {
    assertEquals("finite field flow", formatter.format(glyphs("\uFB01nite_\uFB01eld_\uFB02ow")));
    assertEquals("affine", formatter.format(glyphs("a\uFB03ne")));
  }

  @Test
  void dropsPrivateUseAndInvisibleCharacters() {
    assertEquals("x = y", formatter.format(glyphs("x_\uE001=\u200B_y\uFEFF")));
  }

  @Test
  void softHyphenAtLineEndJoinsWord() {
    assertEquals("homomorphism", formatter.format(glyphs("homo\u00AD|morphism")));
  }

  @Test
  void keepsMathSymbols() {
    assertEquals("∀ε > 0 ∃δ", formatter.format(glyphs("∀ε_>_0_∃δ")));
  }

  @Test
  void trimsLeadingAndTrailingSeparators() {
    assertEquals("word", formatter.format(glyphs("_|#word_|#")));
  }

  @Test
  void whitespaceCharacterGlyphsActAsSpaces() {
    assertEquals("a b", formatter.format(glyphs("a \u00A0b")));
  }

  @Test
  void emptySelectionGivesEmptyText() {
    assertEquals("", formatter.format(glyphs("_|\uE000")));
  }
}
