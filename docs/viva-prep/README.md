# Viva preparation: self-run walkthrough and dry-run Q&A

Each member prepares on their own. Nobody depends on a teammate: each member's own AI assistant (for example Claude Code opened in this repository) is the examiner and the judge, and the member is responsible for holding the session and recording the result. This is the team's response to risk R8: evidence that each member can explain their own module, pattern, refactoring and tests without notes.

| Member | Pack (questions, model answers, weak spots) | Example session (format only) |
|---|---|---|
| Tughral Hussain | [tughral-viva-prep.md](tughral-viva-prep.md) | [examples/tughral-example-session.md](examples/tughral-example-session.md) |
| Muhammad Ibrahim | [ibrahim-viva-prep.md](ibrahim-viva-prep.md) | [examples/ibrahim-example-session.md](examples/ibrahim-example-session.md) |
| Hassan Khalid | [hassan-viva-prep.md](hassan-viva-prep.md) | [examples/hassan-example-session.md](examples/hassan-example-session.md) |

The packs are preparation material written by an AI assistant. The example sessions show what a session and its judging look like; their answers were written by the assistant, not by the member. Neither is a record of a walkthrough or of a Q&A.

## The three steps

1. **Prepare.** Read your own pack, or ask your assistant to explain parts of your code. Close the pack before step 2.
2. **Walkthrough and dry-run Q&A, in one session.** Start a new assistant session in this repository (`git checkout develop && git pull` first, so line numbers match) and paste the prompt below with your name filled in. The session has two parts: the Q&A, then the walkthrough, where you explain your whole module from start to finish in your own words. Answer from memory: do not open the code, the pack, the example or any notes while answering.
3. **Record.** Add the scorecard the assistant gives at the end to the results table below, in a PR, with the date. Record what happened, including weak answers. R8 in `qa/risk-register.md` is updated from this table only.

## Prompt to paste

```text
Run a viva walkthrough and dry-run Q&A for me. I am <NAME>, a member of
the MicroLend team. My preparation pack is docs/viva-prep/<file>.md.
Read it and the code on develop yourself, but do not show me the pack,
its answers or any code while we go. You are the examiner and the judge.

1. Ask me one question at a time, about 12 in total, mixed across: my
   module, my design pattern, my refactoring, the tests I wrote, money
   handling, concurrency and the weak spots listed in my pack. Ask a
   "why not X?" follow-up when an answer is thin, as an examiner would.
2. After each answer, judge it against the code, not against the pack's
   wording: Solid, Partly right or Wrong. Say what I missed or got wrong,
   and what the code actually does, with file:line. Then ask the next one.
3. Walkthrough: I explain my whole module from start to finish in my own
   words, and you list the gaps.
4. End with a scorecard: date, number of questions, Solid / Partly / Wrong
   counts, the walkthrough verdict, the topics I must revise, and one line
   saying I answered without notes. Do not soften the result.

If I ask for a hint or look something up, mark that answer as assisted.
```

## Results

| Date | Member | Questions | Solid / Partly / Wrong | Walkthrough | Topics to revise | Notes |
|---|---|---|---|---|---|---|
| | Tughral Hussain | | | | | |
| | Muhammad Ibrahim | | | | | |
| | Hassan Khalid | | | | | |
