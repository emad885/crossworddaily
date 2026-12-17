# Data sources and licences

These files are used only by the offline generator; they are never shipped in the app.

## words.txt — derived from SCOWL 2020.12.07

Built by `scripts/build_wordlist.py` from SCOWL (Spell Checker Oriented Word Lists),
http://wordlist.aspell.net/. Each word's score comes from its SCOWL size level.
The SCOWL copyright notice, which must accompany copies, follows:

```
The collective work is Copyright 2000-2018 by Kevin Atkinson as well
as any of the copyrights mentioned below:

  Copyright 2000-2018 by Kevin Atkinson

  Permission to use, copy, modify, distribute and sell these word
  lists, the associated scripts, the output created from the scripts,
  and its documentation for any purpose is hereby granted without fee,
  provided that the above copyright notice appears in all copies and
  that both that copyright notice and this permission notice appear in
  supporting documentation. Kevin Atkinson makes no representations
  about the suitability of this array for any purpose. It is provided
  "as is" without express or implied warranty.

```

The full SCOWL copyright file, including the notices for its component lists, is
`SCOWL-Copyright.txt` in this folder.

## blocked.txt — derived from LDNOOBW

"List of Dirty, Naughty, Obscene, and Otherwise Bad Words" (English list) by Shutterstock
and contributors, https://github.com/LDNOOBW/List-of-Dirty-Naughty-Obscene-and-Otherwise-Bad-Words,
licensed under CC BY 4.0 (https://creativecommons.org/licenses/by/4.0/).
Changes: kept only single words made of letters A–Z, converted to uppercase.
