/*
 * This file is part of Quelea, free projection software for churches.
 *
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package org.quelea.data.chord;

import java.util.List;
import java.util.Map;

/**
 * Transposes a chord down or up a certain number of semitones.
 *
 * @author Michael
 */
public class ChordTransposer {

    /**
     * Internal class containing the actual chord letter and the "tail"
     * (whatever comes after the chord letter.)
     */
    private static class ChordTail {

        private final String chord;
        private final String tail;

        /**
         * Create a new chord tail object.
         *
         * @param chord the chord.
         * @param tail the tail.
         */
        ChordTail(String chord, String tail) {
            this.chord = chord;
            this.tail = tail;
        }
    }
    /**
     * The most natural keys in order, starting at A.
     */
    private static final List<String> TRANSPOSE_STEPS = List.of(
            "A", "Bb", "B", "C", "C#", "D", "Eb", "E", "F", "F#", "G", "Ab");
    /**
     * "Naturalised" form of each enharmonic chord - A# is more commonly
     * represented as Bb for instance.
     */
    private static final Map<String, String> NATURALISED = Map.of(
            "A#", "Bb", "B#", "C", "Cb", "B", "Db", "C#", "D#", "Eb",
            "E#", "F", "Fb", "E", "Gb", "F#", "G#", "Ab");
    /**
     * Sharp version of the flat chords that TRANSPOSE_STEPS can produce.
     */
    private static final Map<String, String> SHARP_OF = Map.of(
            "Bb", "A#", "Eb", "D#", "Ab", "G#");
    /**
     * Flat version of the sharp chords that TRANSPOSE_STEPS can produce.
     */
    private static final Map<String, String> FLAT_OF = Map.of(
            "C#", "Db", "F#", "Gb");
    /**
     * Keys without sharps or flats in their name that are treated as sharp.
     */
    private static final List<String> SHARP_KEYS = List.of(
            "D", "E", "G", "A", "B", "C", "Em", "Bm", "Am");
    /*
     * Sometimes we have E/G# like chords, the second part (after the forward
     * slash) is the chord2, tail2 variables.
     */
    private String chord;
    private String chord2;
    private String tail;
    private String tail2;

    /**
     * Create a new chord transposer.
     *
     * @param chord the chord to transpose.
     */
    public ChordTransposer(String chord) {
        if(chord == null) {
            return;
        }
        String[] parts = chord.trim().split("/", -1);
        ChordTail ct = sanitise(parts[0]);
        this.chord = ct.chord;
        tail = ct.tail;
        if(parts.length > 1) {
            ChordTail ct2 = sanitise(parts[1]);
            chord2 = ct2.chord;
            tail2 = ct2.tail;
        }
    }

    /**
     * Put the correct capitalisation on the input and set the tail. The German
     * "H" is read as B and the Unicode accidentals (♭, ♯) as b and #.
     *
     * @param chord the chord to sanitise
     * @return sanitised chord.
     */
    private static ChordTail sanitise(String chord) {
        if(chord.isEmpty()) {
            return new ChordTail("", "");
        }
        char letter = Character.toUpperCase(chord.charAt(0));
        String note = String.valueOf(letter == 'H' ? 'B' : letter);
        String localTail = chord.substring(1);
        if(!localTail.isEmpty()) {
            String accidental = accidental(localTail.charAt(0));
            if(!accidental.isEmpty()) {
                note += accidental;
                localTail = localTail.substring(1);
            }
        }
        return new ChordTail(NATURALISED.getOrDefault(note, note), localTail);
    }

    /**
     * Get the accidental represented by the given character.
     *
     * @param c the character after the chord letter.
     * @return "b", "#" or an empty string if the character is not an
     * accidental.
     */
    private static String accidental(char c) {
        return switch(c) {
            case 'b', 'B', '♭' -> "b";
            case '#', '♯' -> "#";
            default -> "";
        };
    }

    /**
     * Transpose the given chord by the given number of semitones.
     *
     * @param semitones the number of semitones to transpose by, positive or
     * negative.
     * @param newKey the new key to transpose to.
     * @return the new, transposed chord.
     */
    public String transpose(int semitones, String newKey) {
        if(chord == null) {
            return null;
        }
        String transposedChord = transposeNote(chord, semitones);
        if(transposedChord == null) {
            transposedChord = chord;
        }
        else if(newKey != null) {
            transposedChord = toSharpFlat(isSharpKey(newKey), transposedChord);
        }
        transposedChord += tail;
        if(chord2 == null || chord2.isEmpty()) {
            return transposedChord;
        }
        String transposedChord2 = transposeNote(chord2, semitones);
        if(transposedChord2 == null) {
            return transposedChord + "/" + chord2 + tail2;
        }
        return transposedChord + "/"
                + toSharpFlat(isSharpKey(transposedChord), transposedChord2 + tail2);
    }

    /**
     * Move a single note (as found in TRANSPOSE_STEPS) by the given number of
     * semitones. The semitones are reduced modulo 12 first, so any int value
     * is accepted without overflow.
     *
     * @param note the note to transpose.
     * @param semitones the number of semitones, positive or negative.
     * @return the transposed note, or null if the note is not recognised.
     */
    private static String transposeNote(String note, int semitones) {
        int index = TRANSPOSE_STEPS.indexOf(note);
        if(index < 0) {
            return null;
        }
        int steps = TRANSPOSE_STEPS.size();
        return TRANSPOSE_STEPS.get(Math.floorMod(index + semitones % steps, steps));
    }

    /**
     * Convert a certain chord that's either a sharp or a flat into a sharp or a
     * flat chord (A# into Bb for instance.) Chords that are already in their
     * form proposed for conversion are returned unchanged.
     *
     * @param sharp true if this chord should be converted into a sharp chord,
     * false if it should be converted into a flat chord.
     * @param chord the chord to convert.
     * @return the converted chord.
     */
    private static String toSharpFlat(boolean sharp, String chord) {
        if(sharp == isSharpKey(chord)) {
            return chord;
        }
        Map<String, String> conversion = sharp ? SHARP_OF : FLAT_OF;
        return conversion.getOrDefault(chord, chord);
    }

    /**
     * Determine if the given key should use mainly sharps or flats. For
     * instance, A contains 5 sharps so is a sharp key, F contains 1 flat so is
     * a flat key. For keys like Am and C with no sharps or flats, at present
     * just return sharp.
     *
     * @param chord the chord to check.
     * @return true if the key is sharp, false if it's flat.
     */
    private static boolean isSharpKey(String chord) {
        if(chord.contains("#")) {
            return true;
        }
        if(chord.contains("b")) {
            return false;
        }
        return SHARP_KEYS.contains(chord);
    }
}
