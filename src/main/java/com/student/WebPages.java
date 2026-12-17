package com.student;

import java.util.List;
import java.util.Locale;

/**
 * HTML for the web interface. All text that came from the user is escaped before it is written.
 */
final class WebPages {

    private static final String TITLE = "Engineering Student Result System";

    private WebPages() {
    }

    // ------------------------------------------------------------------ form page

    static String formPage(FormData data, List<String> errors) {
        StringBuilder body = new StringBuilder();

        body.append("<section class=\"card\">\n");
        body.append("<h2>Enter student marks</h2>\n");
        body.append("<p class=\"hint\">Fill in the student's details and marks for each subject, then calculate the result.</p>\n");

        if (!errors.isEmpty()) {
            body.append("<div class=\"errors\" role=\"alert\"><strong>Please fix the following:</strong><ul>\n");
            for (String error : errors) {
                body.append("<li>").append(escape(error)).append("</li>\n");
            }
            body.append("</ul></div>\n");
        }

        body.append("<form method=\"post\" action=\"/result\">\n");
        body.append("<div class=\"student-fields\">\n");
        body.append("<label>Student name<input name=\"name\" required maxlength=\"")
                .append(FormData.MAX_NAME_LENGTH).append("\" value=\"").append(escape(data.getName()))
                .append("\" placeholder=\"e.g. Aviksha\"></label>\n");
        body.append("<label>USN<input name=\"usn\" required maxlength=\"10\" value=\"")
                .append(escape(data.getUsn()))
                .append("\" placeholder=\"e.g. 4VV24CI022\" pattern=\"[1-9][A-Za-z]{2}[0-9]{2}[A-Za-z]{2}[0-9]{3}\""
                        + " title=\"Format like 4VV24CI022\" class=\"upper\"></label>\n");
        body.append("</div>\n");

        body.append("<table class=\"subjects\">\n<thead><tr><th>Subject</th><th class=\"num\">Marks (0-100)</th>"
                + "<th class=\"num\">Credits (1-5)</th><th></th></tr></thead>\n<tbody id=\"subjects\">\n");
        List<FormData.SubjectInput> rows = data.getSubjects().isEmpty()
                ? List.of(new FormData.SubjectInput("", "", ""))
                : data.getSubjects();
        for (FormData.SubjectInput row : rows) {
            body.append("<tr>")
                .append("<td><input name=\"subjectName\" required maxlength=\"")
                .append(FormData.MAX_SUBJECT_NAME_LENGTH).append("\" value=\"").append(escape(row.name()))
                .append("\" placeholder=\"e.g. Mathematics\" aria-label=\"Subject name\"></td>")
                .append("<td class=\"num\"><input name=\"marks\" type=\"number\" min=\"0\" max=\"100\" required value=\"")
                .append(escape(row.marks())).append("\" aria-label=\"Marks\"></td>")
                .append("<td class=\"num\"><input name=\"credits\" type=\"number\" min=\"1\" max=\"5\" required value=\"")
                .append(escape(row.credits())).append("\" aria-label=\"Credits\"></td>")
                .append("<td><button type=\"button\" class=\"icon\" onclick=\"removeRow(this)\""
                        + " aria-label=\"Remove subject\" title=\"Remove subject\">&times;</button></td>")
                .append("</tr>\n");
        }
        body.append("</tbody>\n</table>\n");

        body.append("<div class=\"actions\">\n");
        body.append("<button type=\"button\" class=\"secondary\" onclick=\"addRow()\">+ Add subject</button>\n");
        body.append("<span class=\"spacer\"></span>\n");
        body.append("<a class=\"link\" href=\"/?new\">Start with a blank form</a>\n");
        body.append("<button type=\"submit\" class=\"primary\">Calculate result</button>\n");
        body.append("</div>\n");
        body.append("</form>\n");
        body.append("</section>\n");

        body.append(gradingScale());
        body.append(FORM_SCRIPT);
        return layout("Enter marks", body.toString());
    }

    // ---------------------------------------------------------------- result page

    static String resultPage(Student student, FormData data) {
        List<Subject> subjects = student.getSubjects();
        boolean pass = GradeCalculator.isPass(subjects);
        StringBuilder body = new StringBuilder();

        body.append("<section class=\"card\">\n");
        body.append("<div class=\"result-head\">\n<div>\n<h2>Result report</h2>\n");
        body.append("<p class=\"student\"><span>Name</span> ").append(escape(student.getName()))
            .append("<br><span>USN</span> ").append(escape(student.getUsn())).append("</p>\n</div>\n");
        body.append("<div class=\"badge ").append(pass ? "pass" : "fail").append("\">")
            .append(GradeCalculator.getResultStatus(subjects)).append("</div>\n</div>\n");

        body.append("<div class=\"tiles\">\n");
        body.append(tile("Total marks", GradeCalculator.calculateTotal(subjects)
                + " / " + GradeCalculator.calculateMaxTotal(subjects)));
        body.append(tile("Percentage", String.format(Locale.ROOT, "%.2f%%", GradeCalculator.calculatePercentage(subjects))));
        body.append(tile("SGPA", String.format(Locale.ROOT, "%.2f", GradeCalculator.calculateSgpa(subjects))));
        body.append(tile("Subjects", String.valueOf(subjects.size())));
        body.append("</div>\n");

        body.append("<table class=\"report\">\n<thead><tr><th>#</th><th>Subject</th><th class=\"num\">Marks</th>"
                + "<th class=\"num\">Grade</th><th class=\"num\">Grade points</th><th class=\"num\">Credits</th>"
                + "<th>Performance</th></tr></thead>\n<tbody>\n");
        int index = 1;
        for (Subject subject : subjects) {
            boolean failed = subject.getMarks() < GradeCalculator.PASS_MARKS;
            body.append("<tr").append(failed ? " class=\"failed\"" : "").append(">")
                .append("<td>").append(index++).append("</td>")
                .append("<td>").append(escape(subject.getName())).append("</td>")
                .append("<td class=\"num\">").append(subject.getMarks()).append("</td>")
                .append("<td class=\"num\"><span class=\"grade\">").append(subject.getGrade()).append("</span></td>")
                .append("<td class=\"num\">").append(subject.getGradePoints()).append("</td>")
                .append("<td class=\"num\">").append(subject.getCredits()).append("</td>")
                .append("<td>").append(GradeCalculator.getPerformance(subject.getMarks())).append("</td>")
                .append("</tr>\n");
        }
        body.append("</tbody>\n</table>\n");

        if (!pass) {
            body.append("<p class=\"note\">Result is FAIL because at least one subject is below ")
                .append(GradeCalculator.PASS_MARKS).append(" marks (grade F, 0 grade points).</p>\n");
        }

        // "Edit marks" sends the same values back to the form.
        body.append("<form method=\"post\" action=\"/edit\" class=\"actions no-print\">\n");
        body.append(hidden("name", data.getName())).append(hidden("usn", data.getUsn()));
        for (FormData.SubjectInput row : data.getSubjects()) {
            body.append(hidden("subjectName", row.name()))
                .append(hidden("marks", row.marks()))
                .append(hidden("credits", row.credits()));
        }
        body.append("<button type=\"submit\" class=\"secondary\">Edit marks</button>\n");
        body.append("<a class=\"link\" href=\"/?new\">New student</a>\n");
        body.append("<span class=\"spacer\"></span>\n");
        body.append("<button type=\"button\" class=\"primary\" onclick=\"window.print()\">Print report</button>\n");
        body.append("</form>\n");
        body.append("</section>\n");

        body.append(gradingScale());
        return layout("Result for " + student.getName(), body.toString());
    }

    // ------------------------------------------------------------------ other pages

    static String messagePage(String heading, String message) {
        return layout(heading, "<section class=\"card\"><h2>" + escape(heading) + "</h2><p>" + escape(message)
                + "</p><p><a class=\"link\" href=\"/\">Back to the form</a></p></section>\n");
    }

    // ------------------------------------------------------------------ helpers

    static String escape(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder out = new StringBuilder(text.length());
        for (char c : text.toCharArray()) {
            switch (c) {
                case '&' -> out.append("&amp;");
                case '<' -> out.append("&lt;");
                case '>' -> out.append("&gt;");
                case '"' -> out.append("&quot;");
                case '\'' -> out.append("&#39;");
                default -> out.append(c);
            }
        }
        return out.toString();
    }

    private static String tile(String label, String value) {
        return "<div class=\"tile\"><span>" + label + "</span><strong>" + escape(value) + "</strong></div>\n";
    }

    private static String hidden(String name, String value) {
        return "<input type=\"hidden\" name=\"" + name + "\" value=\"" + escape(value) + "\">\n";
    }

    private static String gradingScale() {
        StringBuilder html = new StringBuilder();
        html.append("<details class=\"card scale no-print\">\n<summary>Grading scale</summary>\n");
        html.append("<table>\n<thead><tr><th>Marks</th><th>Grade</th><th class=\"num\">Grade points</th>"
                + "<th>Performance</th></tr></thead>\n<tbody>\n");
        int[][] bands = {{90, 100}, {80, 89}, {70, 79}, {60, 69}, {55, 59}, {50, 54}, {40, 49}, {0, 39}};
        for (int[] band : bands) {
            html.append("<tr><td>").append(band[0]).append("&ndash;").append(band[1]).append("</td>")
                .append("<td>").append(GradeCalculator.getGrade(band[0])).append("</td>")
                .append("<td class=\"num\">").append(GradeCalculator.getGradePoints(band[0])).append("</td>")
                .append("<td>").append(GradeCalculator.getPerformance(band[0])).append("</td></tr>\n");
        }
        html.append("</tbody>\n</table>\n");
        html.append("<p class=\"hint\">SGPA = &Sigma;(grade points &times; credits) &divide; &Sigma;credits. "
                + "A student passes only if every subject has at least " + GradeCalculator.PASS_MARKS
                + " marks. This is a proposed VTU-style scale; official college rules may differ.</p>\n");
        html.append("</details>\n");
        return html.toString();
    }

    private static String layout(String pageTitle, String body) {
        return "<!DOCTYPE html>\n<html lang=\"en\">\n<head>\n<meta charset=\"utf-8\">\n"
                + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">\n"
                + "<title>" + escape(pageTitle) + " | " + TITLE + "</title>\n"
                + "<style>\n" + CSS + "</style>\n</head>\n<body>\n"
                + "<header><div class=\"wrap\"><h1><a href=\"/\">" + TITLE + "</a></h1>"
                + "<p>Marks, grades, percentage and SGPA for engineering students</p></div></header>\n"
                + "<main class=\"wrap\">\n" + body + "</main>\n"
                + "<footer class=\"wrap no-print\">Built with Java &middot; tested by JUnit in CircleCI &middot; "
                + "shipped as a Docker image</footer>\n"
                + "</body>\n</html>\n";
    }

    private static final String FORM_SCRIPT = """
            <script>
            const MAX_SUBJECTS = %d;
            function addRow() {
              const body = document.getElementById('subjects');
              if (body.rows.length >= MAX_SUBJECTS) {
                alert('You can add at most ' + MAX_SUBJECTS + ' subjects.');
                return;
              }
              const row = body.rows[0].cloneNode(true);
              row.querySelectorAll('input').forEach(input => input.value = '');
              body.appendChild(row);
              row.querySelector('input').focus();
            }
            function removeRow(button) {
              const body = document.getElementById('subjects');
              const row = button.closest('tr');
              if (body.rows.length > 1) {
                row.remove();
              } else {
                row.querySelectorAll('input').forEach(input => input.value = '');
              }
            }
            </script>
            """.formatted(FormData.MAX_SUBJECTS);

    private static final String CSS = """
            :root {
              --ink: #1c2433; --muted: #5b6475; --line: #dfe3ea; --bg: #f3f5f9; --card: #ffffff;
              --brand: #1f3a5f; --accent: #2457c5; --pass: #1d7a46; --pass-bg: #e3f4ea;
              --fail: #b42318; --fail-bg: #fdecea;
            }
            * { box-sizing: border-box; }
            body { margin: 0; font: 16px/1.5 system-ui, -apple-system, "Segoe UI", Roboto, sans-serif;
                   color: var(--ink); background: var(--bg); }
            .wrap { max-width: 920px; margin: 0 auto; padding: 0 20px; }
            header { background: var(--brand); color: #fff; padding: 22px 0 20px; margin-bottom: 28px; }
            header h1 { margin: 0; font-size: 1.5rem; letter-spacing: .2px; }
            header h1 a { color: inherit; text-decoration: none; }
            header p { margin: 4px 0 0; color: #c9d5e6; }
            h2 { margin: 0 0 6px; font-size: 1.25rem; }
            .card { background: var(--card); border: 1px solid var(--line); border-radius: 12px;
                    padding: 24px; margin-bottom: 20px; box-shadow: 0 1px 2px rgba(16,24,40,.04); }
            .hint { color: var(--muted); margin: 0 0 18px; font-size: .95rem; }
            label { display: flex; flex-direction: column; gap: 6px; font-weight: 600; font-size: .9rem; }
            input { font: inherit; padding: 9px 11px; border: 1px solid #c5ccd8; border-radius: 8px;
                    background: #fff; color: var(--ink); width: 100%; }
            input:focus { outline: 2px solid var(--accent); outline-offset: 1px; border-color: var(--accent); }
            input.upper { text-transform: uppercase; }
            .student-fields { display: grid; grid-template-columns: 2fr 1fr; gap: 16px; margin-bottom: 22px; }
            table { width: 100%; border-collapse: collapse; }
            th { text-align: left; font-size: .8rem; text-transform: uppercase; letter-spacing: .4px;
                 color: var(--muted); padding: 8px 10px; border-bottom: 1px solid var(--line); }
            td { padding: 8px 10px; border-bottom: 1px solid var(--line); vertical-align: middle; }
            .num { text-align: right; }
            .subjects td { padding: 6px 6px; border-bottom: 0; }
            .subjects td.num input { text-align: right; max-width: 120px; margin-left: auto; display: block; }
            .subjects th:last-child, .subjects td:last-child { width: 44px; }
            button { font: inherit; font-weight: 600; border-radius: 8px; padding: 10px 18px; cursor: pointer;
                     border: 1px solid transparent; }
            button.primary { background: var(--accent); color: #fff; }
            button.primary:hover { background: #1c47a3; }
            button.secondary { background: #fff; color: var(--accent); border-color: #b9c7e6; }
            button.secondary:hover { background: #eef3fc; }
            button.icon { background: none; color: var(--muted); font-size: 1.3rem; padding: 2px 10px; }
            button.icon:hover { color: var(--fail); background: var(--fail-bg); }
            .actions { display: flex; align-items: center; gap: 14px; margin-top: 20px; flex-wrap: wrap; }
            .spacer { flex: 1; }
            a.link { color: var(--accent); }
            .errors { background: var(--fail-bg); border: 1px solid #f3b8b2; color: #7a1a12;
                      border-radius: 8px; padding: 12px 16px; margin-bottom: 18px; }
            .errors ul { margin: 6px 0 0; padding-left: 20px; }
            .result-head { display: flex; justify-content: space-between; align-items: flex-start; gap: 16px; }
            .student { margin: 6px 0 0; font-size: 1.05rem; }
            .student span { display: inline-block; width: 56px; color: var(--muted); font-size: .85rem; }
            .badge { font-weight: 800; font-size: 1.3rem; letter-spacing: 1px; padding: 8px 20px;
                     border-radius: 999px; }
            .badge.pass { background: var(--pass-bg); color: var(--pass); }
            .badge.fail { background: var(--fail-bg); color: var(--fail); }
            .tiles { display: grid; grid-template-columns: repeat(4, 1fr); gap: 12px; margin: 22px 0; }
            .tile { border: 1px solid var(--line); border-radius: 10px; padding: 12px 14px; }
            .tile span { display: block; color: var(--muted); font-size: .8rem; text-transform: uppercase;
                         letter-spacing: .4px; }
            .tile strong { font-size: 1.45rem; font-variant-numeric: tabular-nums; }
            .report td { font-variant-numeric: tabular-nums; }
            .grade { display: inline-block; min-width: 34px; text-align: center; font-weight: 700;
                     background: #eef3fc; color: var(--brand); border-radius: 6px; padding: 1px 6px; }
            tr.failed td { background: var(--fail-bg); }
            tr.failed .grade { background: var(--fail); color: #fff; }
            .note { color: var(--fail); margin: 14px 0 0; }
            details.scale summary { cursor: pointer; font-weight: 700; }
            details.scale table { margin: 14px 0; }
            details.scale .hint { margin: 0; }
            footer { color: var(--muted); font-size: .85rem; padding: 6px 20px 30px; }
            @media (max-width: 640px) {
              .student-fields { grid-template-columns: 1fr; }
              .tiles { grid-template-columns: repeat(2, 1fr); }
              .report th:nth-child(5), .report td:nth-child(5),
              .report th:nth-child(7), .report td:nth-child(7) { display: none; }
            }
            @media print {
              body { background: #fff; }
              header { background: none; color: var(--ink); margin: 0; }
              header p { color: var(--muted); }
              .card { border: 0; box-shadow: none; padding: 0; }
              .no-print { display: none !important; }
            }
            """;
}
