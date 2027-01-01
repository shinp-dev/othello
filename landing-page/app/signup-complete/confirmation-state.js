export const SIGNUP_CONFIRMATION_STATE = Object.freeze({
  CHECKING: "checking",
  SUCCESS: "success",
  EXPIRED: "expired",
  FAILURE: "failure",
});

export const SIGNUP_CONFIRMATION_MESSAGE = Object.freeze({
  [SIGNUP_CONFIRMATION_STATE.CHECKING]: {
    title: "メールアドレスの確認結果を確認しています…",
    notice: "しばらくお待ちください。",
    action: null,
    detail: null,
  },
  [SIGNUP_CONFIRMATION_STATE.SUCCESS]: {
    title: "登録完了",
    notice: "メールアドレスの確認が完了しました。",
    action: "現在のアプリは登録やログインなしで遊べます。",
    detail: "旧アカウントの削除を希望する場合は、このページ下部の「アカウント削除」を開いてください。",
  },
  [SIGNUP_CONFIRMATION_STATE.EXPIRED]: {
    title: "確認リンクの期限が切れています",
    notice: "確認リンクの有効期限が切れたため、メールアドレスを確認できませんでした。",
    action: "アカウント不要版をお使いの場合は、登録せずに遊べます。",
    detail: "旧アカウントについては、下の「アカウント削除」から手順を確認できます。",
  },
  [SIGNUP_CONFIRMATION_STATE.FAILURE]: {
    title: "メールアドレスを確認できませんでした",
    notice: "確認リンクが無効か、メールアドレスの確認処理に失敗しました。",
    action: "アカウント不要版をお使いの場合は、登録せずに遊べます。",
    detail: "旧アカウントについては、下の「アカウント削除」から手順を確認できます。",
  },
});

export function resolveSignupConfirmationState(hash = "", search = "") {
  const hashParams = new URLSearchParams(hash.replace(/^#/, ""));
  const searchParams = new URLSearchParams(search.replace(/^\?/, ""));
  const value = (name) => hashParams.get(name) ?? searchParams.get(name);
  const error = value("error");
  const errorCode = value("error_code");
  const errorDescription = value("error_description") ?? "";

  if (!error && !errorCode && !errorDescription && hashParams.get("access_token") && hashParams.get("type") === "signup") {
    return SIGNUP_CONFIRMATION_STATE.SUCCESS;
  }
  if (errorCode === "otp_expired" || /expired/i.test(errorDescription)) {
    return SIGNUP_CONFIRMATION_STATE.EXPIRED;
  }
  return SIGNUP_CONFIRMATION_STATE.FAILURE;
}
