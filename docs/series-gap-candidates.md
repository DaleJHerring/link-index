# Series gap candidates

Nine of the 16 missing parts have a candidate video. Each id comes from TheTVDB or a series wiki, and the order and dates were cross-checked against several sources. Since Dec 16, 2026 all nine load into the app's review queue as pending links, with their series, watch order, collection and note (`candidates` in `src/main/resources/seed/seed.json`). They load once into new and existing databases; one you delete or reject doesn't come back.

**To approve one:** sign in, open **Pending** and press **Check channel**. The app asks YouTube who uploaded the video, saves that channel and shows YouTube's own title. When the channel is the creator's own (LOCAL58TV, Kane Pixels or Petscop), the flags clear and **Approve** puts it live. A re-upload shows "Other parts of this series come from a different channel": reject it. The agents' test machine can't reach YouTube, so none has been checked yet.

| Series | Part | Title (per source) | Video id | Channel (per source) | Uploaded | Source |
|---|---|---|---|---|---|---|
| LOCAL58 | 3 | [You Are On The Fastest Available Route](https://www.youtube.com/watch?v=jh09uIN6tl0) | `jh09uIN6tl0` | LOCAL58TV | 2016-06 | [thetvdb.com](https://thetvdb.com/series/local58/episodes/7302819) |
| LOCAL58 | 4 | [ＬＯＣＡＬ５８ＴＶ - STATION ID](https://www.youtube.com/watch?v=4MEHCJVhyZ0) | `4MEHCJVhyZ0` | LOCAL58TV | 2017-11 | [thetvdb.com](https://thetvdb.com/series/local58/episodes/7302823) |
| Backrooms (Kane Pixels) | 1 | [The Backrooms (Found Footage)](https://www.youtube.com/watch?v=H4dGpz6cnHo) | `H4dGpz6cnHo` | Kane Pixels | 2022-01 | [en.wikipedia.org](https://en.wikipedia.org/wiki/Kane_Parsons) |
| Backrooms (Kane Pixels) | 2 | [Backrooms - The Third Test](https://www.youtube.com/watch?v=tvmEc7JhR0E) | `tvmEc7JhR0E` | Kane Pixels | 2022-01 | [thetvdb.com](https://thetvdb.com/series/the-backrooms/episodes/9198543) |
| Backrooms (Kane Pixels) | 3 | [Backrooms - First Contact](https://www.youtube.com/watch?v=eXdIDjzy6KY) | `eXdIDjzy6KY` | Kane Pixels | 2022-01 | [thetvdb.com](https://thetvdb.com/series/the-backrooms/episodes/9198544) |
| Backrooms (Kane Pixels) | 4 | [Backrooms - Missing Persons](https://www.youtube.com/watch?v=py6c5NaHeB8) | `py6c5NaHeB8` | Kane Pixels | 2022-01 | [thetvdb.com](https://thetvdb.com/series/the-backrooms/episodes/9198545) |
| Petscop | 1 | [Petscop](https://www.youtube.com/watch?v=6e6RK8o1fcs) | `6e6RK8o1fcs` | Petscop | 2017-03 | [theghostinmymachine.com](https://theghostinmymachine.com/2017/06/05/the-weird-part-of-youtube-petscop-haunted-video-games-and-the-candace-newmaker-theory/) |
| Petscop | 2 | [Petscop 2](https://www.youtube.com/watch?v=teJDdkWHAdw) | `teJDdkWHAdw` | Petscop | 2017-04 | [theghostinmymachine.com](https://theghostinmymachine.com/2017/06/05/the-weird-part-of-youtube-petscop-haunted-video-games-and-the-candace-newmaker-theory/) |
| Petscop | 3 | [Petscop 3](https://www.youtube.com/watch?v=FqyhmoMdeC8) | `FqyhmoMdeC8` | Petscop | 2017-04 | [kotaku.com](https://kotaku.com/people-are-trying-to-find-the-truth-about-a-creepy-unfi-1794538825) |

## Still missing

- **Petscop parts 4 to 10.** No source gave their ids: on Dec 16 TheTVDB's season page, two Petscop wiki pages and TV Tropes' recap were read and none links the videos. Two weak leads: `hta3dc5qDNw` for part 5 (a search title only; re-uploads share titles) and `RAM0bcJnijg` for part 10 (an unlabeled link). Add either as a pending link and press **Check channel** before approving it.

  | Part | Uploaded (per [TheTVDB](https://www.thetvdb.com/series/petscop/seasons/official/1)) |
  |---|---|
  | 4 | April 7, 2017 |
  | 5 | April 11, 2017 |
  | 6 | April 20, 2017 |
  | 7 | April 29, 2017 |
  | 8 | May 9, 2017 |
  | 9 | May 24, 2017 |
  | 10 | May 31, 2017 |

  The fastest way to fill these: open the Petscop channel's video list on YouTube, sort by oldest, and paste each part's address into the add form; the app fills the title and channel itself.

## Notes on order

- **LOCAL58:** Wikipedia counts STATION ID as a trailer, not an episode. TheTVDB and TV Tropes put it 4th, which keeps Show For Children at 5, as the index already has it.
- **Backrooms:** the fan wiki counts two ARG files as entries; TheTVDB lists them as specials. TheTVDB's numbering matches the index's parts 5 and 6.
- **Petscop:** TheTVDB dates part 1 to February 2017; four other sources say March 2017.
