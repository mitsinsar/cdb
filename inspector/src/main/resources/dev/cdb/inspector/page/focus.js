export function focusedPathIn(container) {
  const focused = document.activeElement;
  if (focused === null || !container.contains(focused)) {
    return null;
  }
  return focused.dataset.path ?? null;
}

export function refocus(container, path) {
  if (path === null) {
    return;
  }
  const match = Array.from(container.querySelectorAll("button")).find(function (button) {
    return button.dataset.path === path;
  });
  if (match) {
    match.focus({ preventScroll: true });
  }
}
