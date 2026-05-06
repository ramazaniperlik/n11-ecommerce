<#import "template.ftl" as layout>
<@layout.registrationLayout displayMessage=!messagesPerField.existsError('username','password') displayInfo=false; section>
  <#if section = "header">
    
  <#elseif section = "form">
    <style>
      :root {
        --purple: #4f2ee8;
        --purple-dark: #4126c9;
        --line: #e5e7ee;
        --text: #22252f;
        --muted: #7a8093;
      }
      *, *::before, *::after { box-sizing: border-box; }
      body { background: #f5f6fa; font-family: Inter, Arial, sans-serif; }
      .n11-wrap { min-height: 100vh; display: grid; place-items: center; padding: 20px; }
      .n11-card { width: 100%; max-width: 400px; background: #fff; border: 1px solid var(--line); border-radius: 12px; padding: 20px; }
      .n11-brand { display: inline-flex; align-items: center; text-decoration: none; margin-bottom: 14px; }
      .n11-brand-logo { height: 38px; width: auto; display: block; }
      .n11-title { margin: 0 0 14px; font-size: 28px; font-weight: 700; color: var(--text); }
      .n11-social { width: 100%; height: 44px; border: 1px solid var(--line); border-radius: 10px; background: #fff; margin-bottom: 10px; font-size: 14px; font-weight: 600; color: #2f3442; }
      .n11-divider { text-align: center; color: var(--muted); font-size: 12px; margin: 6px 0 12px; }
      .n11-input { width: 100%; max-width: 100%; height: 42px; border: 1px solid var(--line); border-radius: 10px; padding: 0 12px; font-size: 14px; outline: none; margin-bottom: 10px; display:block; }
      .n11-input:focus { border-color: var(--purple); box-shadow: 0 0 0 3px rgba(79,46,232,.12); }
      .n11-row { display: flex; justify-content: space-between; align-items: center; margin: 4px 0 10px; font-size: 13px; }
      .n11-row a { color: var(--purple); text-decoration: none; font-weight: 600; }
      .n11-submit { width: 100%; max-width: 100%; height: 44px; border: none; border-radius: 10px; background: var(--purple); color: #fff; font-size: 15px; font-weight: 700; cursor: pointer; }
      .n11-submit:hover { background: var(--purple-dark); }
      .n11-signup { margin-top: 10px; width: 100%; max-width: 100%; height: 40px; border: 1px solid var(--line); border-radius: 10px; background: #fff; color: #2f3442; font-size: 14px; font-weight: 600; cursor: pointer; }
      .n11-signup:hover { border-color: #cfd4e3; }
      .n11-error { background: #fff1f1; color: #a83b3b; border: 1px solid #ffcaca; border-radius: 8px; padding: 10px 12px; font-size: 13px; margin-bottom: 10px; }
      #kc-header, #kc-header-wrapper, #kc-page-title { display: none !important; }
      #kc-form-wrapper, #kc-content-wrapper { all: unset; }
      #kc-form-login { width: 100%; margin: 0; }
      .n11-field { width: 100%; display: block; }
      .n11-field + .n11-field { margin-top: 2px; }
      .n11-actions { margin-top: 8px; }
    </style>

    <div class="n11-wrap">
      <div>
        <a href="${client.baseUrl!'http://127.0.0.1:5173/'}" class="n11-brand" aria-label="n11">
          <img src="http://127.0.0.1:5173/src/assets/images/logo.png" alt="n11" class="n11-brand-logo" />
        </a>

        <div class="n11-card">
          <h1 class="n11-title">Giriş Yap</h1>

          <button type="button" class="n11-social" disabled>Google ile devam et</button>
          <button type="button" class="n11-social" disabled>Apple ile devam et</button>
          <div class="n11-divider">veya e-posta ile giriş yap</div>

          <#if message?has_content && (message.type = 'error')>
            <div class="n11-error">${kcSanitize(message.summary)?no_esc}</div>
          </#if>

          <form id="kc-form-login" onsubmit="login.disabled = true; return true;" action="${url.loginAction}" method="post">
            <div class="n11-field">
              <input
                class="n11-input"
                id="username"
                name="username"
                type="text"
                autofocus
                autocomplete="username"
                placeholder="E-posta"
                value="${(login.username!'')}"
              />
            </div>

            <div class="n11-field">
              <input
                class="n11-input"
                id="password"
                name="password"
                type="password"
                autocomplete="current-password"
                placeholder="Şifre"
              />
            </div>

            <div class="n11-row">
              <label>
                <input id="rememberMe" name="rememberMe" type="checkbox" <#if login.rememberMe??>checked</#if> />
                Beni hatırla
              </label>
              <#if realm.resetPasswordAllowed>
                <a href="${url.loginResetCredentialsUrl}">Şifremi Unuttum</a>
              </#if>
            </div>

            <div class="n11-actions">
              <input class="n11-submit" name="login" id="kc-login" type="submit" value="Giriş Yap" />

              <#if realm.password && realm.registrationAllowed>
                <button type="button" class="n11-signup" onclick="window.location.href='${url.registrationUrl}'">
                  Üye Ol
                </button>
              </#if>
            </div>
          </form>
        </div>
      </div>
    </div>
  </#if>
</@layout.registrationLayout>
