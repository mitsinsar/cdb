import { fillText } from "./templates.js";

const TOKEN_HEADER = "X-Cdb-Token";
const FORBIDDEN = 403;

export const SESSION_PATH = "/api/session";
export const SNAPSHOT_PATH = "/api/snapshot";
export const WINDOWS_PATH = "/api/windows";
export const UNREACHED = { state: "unreached" };
export const token = new URLSearchParams(location.hash.slice(1)).get("token") || "";

export function failureOf(templateId, values) {
  return { templateId: templateId, values: values };
}

export async function fetchJson(path) {
  let response;
  try {
    response = await fetch(path, { headers: { [TOKEN_HEADER]: token }, cache: "no-store" });
  } catch (unreachable) {
    throw failureOf("state-stopped", {});
  }
  return readAnswer(response);
}

async function readAnswer(response) {
  if (response.status === FORBIDDEN) {
    throw failureOf("state-no-token", {});
  }
  const body = await readJson(response);
  if (!response.ok) {
    throw failureOf("state-failed", { message: body.error });
  }
  return body;
}

async function readJson(response) {
  try {
    return await response.json();
  } catch (unreadable) {
    throw failureOf("state-failed", { message: fillText("failure-unreadable", { status: response.status }) });
  }
}
