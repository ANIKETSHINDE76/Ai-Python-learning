# Question File Format (One CSV Per Level)

Each level file must be named exactly:
- level1.csv
- level2.csv
- ...
- level10.csv

Upload all files to Supabase Storage path:
language/python/levels/

Expected columns (exact order):
1. type
2. questionText
3. option1
4. option2
5. option3
6. option4
7. answer
8. expectedOutput

Notes:
- Keep 4 options for every row for UI consistency.
- `type` can be: mcq, code, logic, compiler.
- For normal MCQ rows, expectedOutput can be empty.
- If text contains commas, wrap it in double quotes.
- To include a quote inside text, use double double-quotes.

Compiler row format (no options required):
- `compiler,questionText,answer`
- or `compiler,questionText,answer,expectedOutput`

For compiler rows:
- options are not used and can be omitted.
- if `expectedOutput` is omitted, it defaults to `answer`.

Example row:
mcq,"Which function prints text in Python?",echo(),print(),printf(),write(),print(),

Example compiler row:
compiler,"write a program to reverse 3 digit 123","321"
