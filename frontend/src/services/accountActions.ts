import { api } from "../api/http";
import type { User } from "../types/workspace";

type UserCommand = Partial<User> & { password?: string };

export const saveAccounts = (accounts: UserCommand[]) => api("users", accounts);
export const setAccountActive = (login: string, active: boolean) =>
  saveAccounts([{ login, active }]);
