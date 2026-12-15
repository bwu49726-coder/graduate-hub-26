import { api } from "../api/http";
import type { Row } from "../types/workspace";

type RecordCommand = {
  id?: number;
  kind?: string;
  version?: number;
  op: string;
  note?: string;
  data?: Record<string, string>;
};

export const recordHistory = (id: number) => api(`history/${id}`);
export const submitRecords = (commands: RecordCommand[]) => api("records", commands);
export const deliverRecord = (id: number) => api(`deliver/${id}`, {});
export const uploadAttachment = (file: File) => {
  const body = new FormData();
  body.append("file", file);
  return api("files", body);
};
export const recordCommand = (row: Row, op: string, note = "") => ({
  id: row.id,
  kind: row.kind,
  version: row.version,
  op,
  note,
});
