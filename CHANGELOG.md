# Changelog

<!--
Telegram: end each version's section with a hidden block for the StillCraft chat. Start it with a
line "<!-- tg", then 2-4 short lines in Russian for users (what is new, what is fixed), no markdown,
then close it like any HTML comment. The release notes carry it, and the chat bot posts those lines.
-->

## [1.8.0] - 2026-12-21

### Added
- **A reminder for each habit (#17):** a good habit has «Remind me» with its own hour; around it the habit's creature knocks with a notification if the habit still waits today. Done, on holiday, not its day or the plan met – it keeps quiet. Once a day at most.

### Fixed
- **Notifications are asked for:** picking a reminder asks to be let to notify; before, the evening question could stay silent on Android 13 and later.

<!-- tg
У каждой хорошей привычки теперь своё напоминание: выберите час, и её зверёк постучится, если привычка ещё не отмечена
Сделали раньше – промолчит. Одну привычку можно поставить на утро, другую на вечер
-->

## [1.7.0] - 2026-12-04

### Added
- **A widget (#15):** «The lodge» on the home screen – today's habits with their creatures, how each one goes (days clean, the limit, the plan) and how many of the shy ones are lured today. A plain good habit is ticked with its heart right from the widget; a tap anywhere else opens the app. The shy ones come first, so even a small widget has its hearts.

### Fixed
- **No «now and then» for a limit (#16):** a habit kept within a limit no longer asks «Now and then allowed?» – the limit is its allowance already.

<!-- tg
Появился виджет «Сторожка»: привычки на сегодня и их звери, сердечко можно отметить прямо с главного экрана
Для привычки «не больше…» убрана лишняя строка «Можно иногда?» – меру уже задаёт сам лимит
-->

## [1.6.0] - 2026-12-03

### Added
- **Within a limit:** a bad habit can be kept within a limit instead of given up – no more than so much a day, a week, or both (a cup of coffee a day; two sweets a day and ten a week). Each time is put in with «+1»; the ring on «Today» turns yellow on the last one allowed and red past it, and the sheet says beforehand what one more would mean. Only a day past the limit is a slip, so the run, the trust and the slips allowed a month work as before. A craving not held by the window counts as one more time.

<!-- tg
Вредную привычку можно не бросать совсем, а держать в меру: не больше 1 чашки кофе в день или 2 конфет в день и 10 в неделю
Отмечай каждый раз через «+1»: на последнем разрешённом загорается жёлтый огонёк, а перебор считается срывом
-->

## [1.5.0] - 2026-11-29

### Added
- **Any plan for a good habit (#14):** «How often?» now offers days a week (as before), set days of the week (only a set day missed counts), once in so many days (the clock runs from the last time, and only a run-over counts as missed), or so many times a month. The habit says when it's next due and how long it has kept to its plan.
- **Slips allowed a month (#13):** a bad habit can allow one to four slips a month that cost nothing: the beast doesn't step back and the run goes on. The card shows how many are left this month.
- **Over the plan (#11):** done more than planned is marked with a star («6/5★») and brings a little more trust.

### Changed
- **The two weeks (#12, #10)** are last week and this one, Monday to Sunday; the days still to come wait pale.

### Fixed
- Days off on holiday were lost when a copy was read back from a file.

<!-- tg
Полезной привычке можно задать любую периодичность: дни в неделю, конкретные дни недели, раз в N дней или N раз в месяц
У вредной привычки можно разрешить 1–4 срыва в месяц без потерь – серия не прервётся
Перевыполнение отмечается звёздочкой, а «Две недели» теперь начинаются с понедельника
-->

## [1.4.2] - 2026-11-29

### Fixed
- **The village from Google Play sees this app:** Lingvale installed from Google Play is signed with Google's key, and the bridge answered only the one from GitHub, so its house stood with "signed differently". Now both are answered.

<!-- tg
Lingvale из Google Play теперь видит это приложение: раньше дом в деревне стоял с пометкой «собран другим ключом».
-->

## [1.4.1] - 2026-11-20

### Fixed
- **A counted habit can be made again.** On «How to keep track?» the amount box showed a grey «5» that was only a hint, so «Next» stayed off with no word why. Now «Count how much» puts in a real 5 to change, and an empty box says a number is needed.

<!-- tg
Исправлено: измеримую привычку снова можно завести – на шаге «Как отмечать?» уже стоит число 5, его можно поменять
Если поле пустое, приложение подскажет вписать число
-->

## [1.4.0] - 2026-11-20

### Added
- **A holiday from a good habit (#3):** ill, away or in need of a break, take 3, 7, 14 or 30 days off on the habit's page. Those weeks cost no trust and don't break the run of weeks; the card says till when, and you can come back early.
- **Habits in your own order (#7):** a long press on a habit shows arrows to move it up or down within its group.

### Fixed
- On the day of a slip the count of clean days shows 0, not -1 (#6).
- A good habit's bar on «Today» shows the week, as the number beside it says (#5); a bad habit's still shows the way to its next step.

<!-- tg
Отпуск от полезной привычки: заболел или уехал – эти недели не отнимают доверия и не прерывают серию
Привычки можно расставить в своём порядке – долгое нажатие и стрелки
Исправлено: в день срыва счётчик показывает 0, а не −1, и полоска недели совпадает с числом рядом
-->

## [1.3.1] - 2026-11-19

- **The creatures show up in Lingvale.** A creature met in the last few days came to the village as an egg, and the village hides eggs, so a young lodge stood empty. Now every creature walks there, from a shadow in the thicket to one asleep at your feet.

<!-- tg
Wildling: звери теперь видны в деревне Lingvale – даже те, что появились всего пару дней назад.
-->

## [1.3.0] - 2026-11-18

- **Lingvale can move Wildling to a new phone.** The village saves the copies of all the -ling apps into one file and loads them back on another phone. It is the same copy Settings → Data makes, and Wildling loads it only when you confirm it in Lingvale. A file from a newer Wildling is refused, as in the settings.

<!-- tg
Lingvale теперь умеет переносить Wildling на новый телефон: одна копия на все приложения семейства.
Это тот же файл, что сохраняют настройки, и загружается он только с вашего согласия.
-->

## [1.2.0] - 2026-11-18

- **A copy in a file.** Settings → Data saves everything the app keeps – habits, days, cravings, the journal, the letter, the lodge and the garden – as one file, and reads it back. Move it to a new phone or keep it just in case. ([#4](https://github.com/bigdevwhale/wildlings/issues/4))
- Restoring replaces what is in the app, so it first shows what the file holds and asks. A file that isn't a Wildling copy changes nothing.

<!-- tg
Wildling 1.2.0: перенос на другой телефон – по вашей просьбе из чата.
В настройках появился раздел «Данные»: всё приложение сохраняется в один файл и восстанавливается из него.
Привычки, дни, дневник, письмо, сторожка и грядки переезжают целиком.
-->

## [1.1.0] - 2026-11-17

- **Counted habits.** A good habit can now be counted in amounts instead of ticked: «5 glasses of water a day» or «1000 words a week». Put in how much was done each day – by steps or typed – and the day (or the week) counts once the goal adds up. A weekly amount brings the creature closer in proportion: half the words, half the week's steps. ([#1](https://github.com/bigdevwhale/wildlings/issues/1))
- The creature's page shows today's amount and the total, and its two-week calendar shows each day's amount; tap a day to put in or fix how much it was.

<!-- tg
Wildling 1.1.0: измеримые привычки – по вашей идее из чата.
Теперь полезную привычку можно считать: «5 стаканов воды в день» или «1000 слов в неделю».
Вписываешь, сколько было за день, – и цель закрывается, когда набирается нужное.
-->

## [1.0.0] - 2026-11-17

The first release.

- **Habits as creatures.** A bad habit is a wild beast you tame by not feeding it; a good one is a shy creature you lure by doing it again and again. Trust is worked out from the days themselves: a slip takes a step back, never back to zero.
- **48 invented creatures:** 12 wild and 12 shy for ready habits, 11 of each for habits you name, 4 rare guests.
- **The lodge:** a yard at the forest's edge and a house cut open with four rooms; the sky follows the hour; garden beds and things bought with pinecones.
- **«It came»:** a four-minute sitting by the window with the beast, breathing, small things to do, your reason and a letter to yourself.
- **The journal trail** with the weather inside, milestones on the way, the map of hard days and the cravings: the beast's clock, the sea of waves, causes and what helps.
- **The chronicle** in four tabs, and postcards to share.

<!-- tg
Wildling – новое приложение о привычках. Вредные здесь – дикие звери, полезные – пугливые зверьки.
Не кормишь зверя – и он день за днём подходит ближе: от тени в лесу до сна у очага. Срыв – только шаг назад.
Когда тянет, нажми на фонарь: зверь придёт к окну, и вы вместе переждёте волну.
-->
