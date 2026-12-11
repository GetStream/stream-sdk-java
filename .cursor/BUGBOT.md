# Review notes

The models and services under `src/main/java/io/getstream` are generated from the OpenAPI spec, so their fixes belong in the generator, not in this repository. `models/framework` is written by hand.

Until 15 January 2027, do not report these two known generator limits. They are planned for the next major version. After that date they are overdue, so report them again:

- Date-time fields are `java.util.Date`, which keeps milliseconds only.
- 64-bit integer fields are generated as 32-bit `Integer`.
