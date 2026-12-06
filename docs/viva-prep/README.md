# Viva preparation: self-run dry-run Q&A

Each member can run a dry-run Q&A on their own, with an AI assistant (for example Claude Code opened in this repository) as the examiner and judge. The member answers; the assistant only asks, checks the answer against the code and gives feedback. This is what risk R8 needs: evidence that each member can explain their own module, pattern, refactoring and tests without notes.

| Member | Pack (questions, model answers, weak spots) |
|---|---|
| Tughral Hussain | [tughral-viva-prep.md](tughral-viva-prep.md) |
| Muhammad Ibrahim | [ibrahim-viva-prep.md](ibrahim-viva-prep.md) |
| Hassan Khalid | [hassan-viva-prep.md](hassan-viva-prep.md) |

The packs are preparation material written by an AI assistant. They are not a record of a walkthrough or of a Q&A.

## The three steps

1. **Prepare.** Read your own pack, or ask the assistant to explain parts of your code. Close the pack before step 2.
2. **Dry-run Q&A.** Start a new assistant session in this repository (`git checkout develop && git pull` first, so line numbers match) and paste the prompt below with your name filled in. Answer from memory: do not open the code, the pack or any notes while answering.
3. **Record.** Copy the scorecard the assistant gives at the end into the results table below, in a PR, with the date. Record what happened, including weak answers. R8 is updated from this table only.

## Prompt to paste

```text
Run a viva dry-run Q&A for me. I am <NAME>, a member of the MicroLend team.
My preparation pack is docs/viva-prep/<file>.md. Read it and the code on
develop yourself, but do not show me the pack, its answers or any code
while we go.

1. Ask me one question at a time, about 12 in total, mixed across: my
   module, my design pattern, my refactoring, the tests I wrote, money
   handling, concurrency and the weak spots listed in my pack. Ask a
   "why not X?" follow-up when an answer is thin, as an examiner would.
2. After each answer, judge it against the code, not against the pack's
   wording: Solid, Partly right or Wrong. Say what I missed or got wrong,
   and what the code actually does, with file:line. Then ask the next one.
3. Finish with an explain-it-yourself round: I explain my whole module
   from start to finish in my own words, and you list the gaps.
4. End with a scorecard: date, number of questions, Solid / Partly / Wrong
   counts, the topics I must revise, and one line saying I answered
   without notes. Do not soften the result.

If I ask for a hint or look something up, mark that answer as assisted.
```

## Results

| Date | Member | Questions | Solid / Partly / Wrong | Explain-it-yourself | Topics to revise | Notes |
|---|---|---|---|---|---|---|
| | Tughral Hussain | | | | | |
| | Muhammad Ibrahim | | | | | |
| | Hassan Khalid | | | | | |

A team walkthrough (each member presenting to the other two) is separate. If one is held, record it here as well, with the date, who attended and any question nobody could answer.
