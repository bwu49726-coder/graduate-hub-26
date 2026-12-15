export type Data = Record<string, string>;
export type Field = {
  name: string;
  type: string;
  required: boolean;
  readonly?: boolean;
};
export type Mod = {
  key: string;
  group: string;
  name: string;
  fields: Field[];
  create: boolean;
  manage: boolean;
  flow: string;
};
export type Row = {
  id: number;
  kind: string;
  owner: string;
  submitter: string;
  reasons: string;
  data: Data;
  version: number;
  state: string;
  stage: number;
  steps: string[];
  created: string;
  updated: string;
  edit: boolean;
  review: boolean;
  withdraw: boolean;
};
export type User = {
  login: string;
  name: string;
  role: string;
  department: string;
  active: boolean;
};
export type Message = {
  id: number;
  rid: number;
  title: string;
  seen: boolean;
  created: string;
};
export type Workspace = {
  me: User;
  modules: Mod[];
  rows: Row[];
  users: User[];
  messages: Message[];
  evaluations: Data[];
  demo: boolean;
  gateway: boolean;
  clearance: string[];
};
