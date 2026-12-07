/**
 * The list of Porelo daemons a person's programs reach, kept in one file of this module's own: its
 * format, a reader and writer, and the place of the file.
 *
 * <p>Any program reads and writes the list through these types without knowing any other program
 * that uses it; what a program does not know, it keeps and writes back.
 */
@NullMarked
package org.fuin.porelo.connections;

import org.jspecify.annotations.NullMarked;
