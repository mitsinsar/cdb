import { byId } from "./dom.js";

const PLACEHOLDER = /\{(\w+)\}/g;

function fill(text, values) {
  return text.replace(PLACEHOLDER, function (placeholder, key) {
    return Object.prototype.hasOwnProperty.call(values, key) ? String(values[key]) : placeholder;
  });
}

export function fillText(templateId, values) {
  return fill(byId(templateId).content.textContent.trim(), values);
}

export function cloneTemplate(templateId, values) {
  const clone = byId(templateId).content.cloneNode(true);
  clone.querySelectorAll("[data-fill]").forEach(function (element) {
    element.textContent = fill(element.textContent, values);
  });
  return clone;
}

export function say(templateId, values) {
  byId("status").textContent = fillText(templateId, values);
}
