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

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Transposes a line of chords down or up a certain amount of semitones.
 * @author Michael
 */
public class ChordLineTransposer {

    /**
     * A chord token: letters, digits, accidentals (including the Unicode ♭
     * and ♯) and the slash of an inverted bass. Anything else (spaces,
     * brackets, hyphens) is kept exactly where it is.
     */
    private static final Pattern CHORD = Pattern.compile("[A-Za-z0-9#/♭♯]+");
    /**
     * Repeat marks such as "x2" or "2x", which LineTypeChecker also ignores
     * in a chord line. They are kept unchanged.
     */
    private static final Pattern REPEAT = Pattern.compile("[xX][0-9]+|[0-9]+[xX]");

    private final String line;

    /**
     * Create a new chord line transposer.
     * @param line the line to transpose.
     */
    public ChordLineTransposer(String line) {
        this.line = line;
    }

    /**
     * Transpose the line by the given number of semitones.
     * @param semitones the number of semitones to transpose by, positive or
     * negative.
     * @param newKey the new key to transpose to. This can be null if not known
     * but if it is known it means we can properly transpose chords (otherwise 
     * we can end up with things like E/Ab rather than E/G#.
     * @return the transposed line.
     */
    public String transpose(int semitones, String newKey) {
        String chords = line;
        if(chords.endsWith("//chords")) {
            chords = chords.substring(0, chords.indexOf("//chords"));
        }
        Matcher matcher = CHORD.matcher(chords);
        StringBuilder ret = new StringBuilder();
        while(matcher.find()) {
            String token = matcher.group();
            String transposed = REPEAT.matcher(token).matches()
                    ? token
                    : new ChordTransposer(token).transpose(semitones, newKey);
            matcher.appendReplacement(ret, Matcher.quoteReplacement(transposed));
        }
        matcher.appendTail(ret);
        return ret.toString();
    }

}
