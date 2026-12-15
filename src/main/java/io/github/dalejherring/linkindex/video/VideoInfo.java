package io.github.dalejherring.linkindex.video;

/** What YouTube or Vimeo says about a video: its title and the channel that uploaded it. */
public record VideoInfo(String title, String author, String authorUrl) {
}
