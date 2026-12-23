/* Copy buttons on the Support page. They stay hidden without JavaScript; the addresses can still be selected. */
document.querySelectorAll('[data-copy]').forEach(b => {
  const addr = document.getElementById(b.dataset.copy);
  const msg = b.nextElementSibling;
  b.hidden = false;
  const select = () => {
    const r = document.createRange();
    r.selectNodeContents(addr);
    const s = getSelection();
    s.removeAllRanges();
    s.addRange(r);
    msg.textContent = 'Copying is blocked here. The address is selected: copy it from there.';
  };
  b.addEventListener('click', () => {
    if (!navigator.clipboard) { select(); return; }
    navigator.clipboard.writeText(addr.textContent).then(() => { msg.textContent = 'Address copied.'; }, select);
  });
});
