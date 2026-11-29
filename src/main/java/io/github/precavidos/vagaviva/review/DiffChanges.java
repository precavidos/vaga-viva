package io.github.precavidos.vagaviva.review;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Whether a pull request's diff changes anything the reviewer could praise: a line of code or configuration.
 * Documentation, the plan, the template's tests, comments, blank lines and reindentation do not count. The LLM does
 * not decide this (ADR 0002): in an empty pull request it still praised a diagnosis the student never made.
 */
final class DiffChanges {

	private static final String FILE_START = "diff --git ";

	private static final Pattern NOT_CODE = Pattern.compile("(?:^(?:missoes|docs|\\.vaga-viva|src/test|tests?)/.*)"
			+ "|(?:.*\\.md)|(?:(?:.*/)?(?:LICENSE|\\.gitignore|\\.gitattributes|\\.dockerignore))");

	private static final Pattern SLASH_COMMENT = Pattern.compile("^(?://|/\\*|\\*(?:\\s|/|$)).*");

	private static final Pattern ESCAPE = Pattern.compile("\\\\([0-7]{3}|.)");

	private DiffChanges() {
	}

	static boolean changesCode(String diff) {
		return !changedFiles(diff).isEmpty();
	}

	/** The files with a change worth praising, in the diff's order. */
	static List<String> changedFiles(String diff) {
		if (diff == null) {
			return List.of();
		}
		var changed = new LinkedHashSet<String>();
		String path = "";
		boolean inHunk = false;
		var removed = new ArrayList<String>();
		var added = new ArrayList<String>();
		for (String line : diff.lines().toList()) {
			if (line.startsWith(FILE_START)) {
				if (!removed.equals(added)) {
					changed.add(path);
				}
				removed.clear();
				added.clear();
				path = path(line);
				inHunk = false;
			}
			else if (line.startsWith("@@")) {
				inHunk = true;
			}
			else if (inHunk && !NOT_CODE.matcher(path).matches()) {
				if (line.startsWith("+")) {
					keep(added, path, line);
				}
				else if (line.startsWith("-")) {
					keep(removed, path, line);
				}
			}
		}
		if (!removed.equals(added)) {
			changed.add(path);
		}
		return List.copyOf(changed);
	}

	/** The new path of a file's header line; Git quotes and escapes it when it has accents or odd characters. */
	private static String path(String header) {
		if (header.endsWith("\"")) {
			return unescape(header.substring(header.lastIndexOf(" \"b/") + 4, header.length() - 1));
		}
		// Without a rename both halves name the same file, even when the name itself contains " b/".
		String names = header.substring(FILE_START.length());
		int middle = names.length() / 2;
		if (names.length() > 4 && names.charAt(middle) == ' '
				&& names.substring(2, middle).equals(names.substring(middle + 3))) {
			return names.substring(middle + 3);
		}
		return header.substring(header.lastIndexOf(" b/") + 3);
	}

	/** Git's C-style escapes, read left to right; each octal escape is one byte of the UTF-8 name. */
	private static String unescape(String quoted) {
		String text = ESCAPE.matcher(new String(quoted.getBytes(StandardCharsets.UTF_8), StandardCharsets.ISO_8859_1))
			.replaceAll(m -> Matcher.quoteReplacement(escaped(m.group(1))));
		return new String(text.getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8);
	}

	/** The character an escape stands for; a control character becomes a space. */
	private static String escaped(String escape) {
		if (escape.length() == 3) {
			return String.valueOf((char) Integer.parseInt(escape, 8));
		}
		return escape.equals("\"") || escape.equals("\\") ? escape : " ";
	}

	private static void keep(List<String> lines, String path, String line) {
		String code = line.substring(1).strip();
		if (!code.isEmpty() && !isComment(path, code)) {
			lines.add(code);
		}
	}

	private static boolean isComment(String path, String code) {
		String name = path.substring(path.lastIndexOf('/') + 1);
		if (name.endsWith(".java") || name.endsWith(".ts") || name.endsWith(".js") || name.endsWith(".prisma")) {
			return SLASH_COMMENT.matcher(code).matches();
		}
		if (name.endsWith(".sql")) {
			return code.startsWith("--") || SLASH_COMMENT.matcher(code).matches();
		}
		if (name.endsWith(".xml")) {
			return code.startsWith("<!--") && code.endsWith("-->");
		}
		return code.startsWith("#");
	}

}
