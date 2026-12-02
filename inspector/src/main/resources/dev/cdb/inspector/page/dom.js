export function byId(id) {
  return document.getElementById(id);
}

export function textElement(tagName, text) {
  const element = document.createElement(tagName);
  element.textContent = text;
  return element;
}
