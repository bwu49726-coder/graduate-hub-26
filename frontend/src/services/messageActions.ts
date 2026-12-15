import { api } from "../api/http";

export const setMessageRead = (id: number, seen: boolean) =>
  api("read", { id, seen: seen ? 1 : 0 });
