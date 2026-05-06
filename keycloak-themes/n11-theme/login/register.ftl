<#import "template.ftl" as layout>
<@layout.registrationLayout displayMessage=!messagesPerField.existsError('firstName','lastName','email','username','password','password-confirm','phoneNumber','address') displayInfo=false; section>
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
      .n11-card { width: 100%; max-width: 430px; background: #fff; border: 1px solid var(--line); border-radius: 12px; padding: 20px; }
      .n11-brand { display: inline-flex; align-items: center; text-decoration: none; margin-bottom: 14px; }
      .n11-brand-logo { height: 38px; width: auto; display: block; }
      .n11-head { display:flex; justify-content:space-between; align-items:center; margin-bottom: 12px; }
      .n11-title { margin: 0; font-size: 28px; font-weight: 700; color: var(--text); }
      .n11-login-link { color: var(--purple); font-size: 14px; font-weight: 600; text-decoration: none; }
      .n11-divider { text-align: center; color: var(--muted); font-size: 12px; margin: 6px 0 12px; }
      .n11-grid { display:grid; grid-template-columns:1fr 1fr; gap:10px; }
      .n11-input { width: 100%; max-width: 100%; height: 42px; border: 1px solid var(--line); border-radius: 10px; padding: 0 12px; font-size: 14px; outline: none; margin-bottom: 10px; display:block; }
      .n11-input:focus { border-color: var(--purple); box-shadow: 0 0 0 3px rgba(79,46,232,.12); }
      .n11-row { display: flex; align-items: flex-start; gap: 8px; font-size: 12px; color: #4a5060; line-height: 1.4; margin-bottom: 10px; }
      .n11-submit { width: 100%; max-width: 100%; height: 44px; border: none; border-radius: 10px; background: var(--purple); color: #fff; font-size: 15px; font-weight: 700; cursor: pointer; }
      .n11-submit:hover { background: var(--purple-dark); }
      .n11-error { background: #fff1f1; color: #a83b3b; border: 1px solid #ffcaca; border-radius: 8px; padding: 10px 12px; font-size: 13px; margin-bottom: 10px; }
      #kc-header, #kc-header-wrapper, #kc-page-title { display: none !important; }
      #kc-form-wrapper, #kc-content-wrapper { all: unset; }
      #kc-register-form { width:100%; margin:0; }
      @media (max-width: 560px){ .n11-grid{ grid-template-columns:1fr;} }
    </style>

    <div class="n11-wrap">
      <div>
        <a href="${client.baseUrl!'http://127.0.0.1:5173/'}" class="n11-brand" aria-label="n11">
          <img src="http://127.0.0.1:5173/src/assets/images/logo.png" alt="n11" class="n11-brand-logo" />
        </a>

        <div class="n11-card">
          <div class="n11-head">
            <h1 class="n11-title">Üye Ol</h1>
            <a class="n11-login-link" href="${url.loginUrl}">Giriş Yap</a>
          </div>

          <div class="n11-divider">e-posta ile kayıt ol</div>

          <#if message?has_content && (message.type = 'error')>
            <div class="n11-error">${kcSanitize(message.summary)?no_esc}</div>
          </#if>

          <form id="kc-register-form" action="${url.registrationAction}" method="post">
            <div class="n11-grid">
              <input class="n11-input" type="text" id="firstName" name="firstName" value="${(register.formData.firstName!'')}" placeholder="Ad" />
              <input class="n11-input" type="text" id="lastName" name="lastName" value="${(register.formData.lastName!'')}" placeholder="Soyad" />
            </div>

            <input class="n11-input" type="text" id="phoneNumber" name="phoneNumber" value="${(register.formData.phoneNumber!'')}" autocomplete="tel" placeholder="Cep Telefonu" />

            <input class="n11-input" type="email" id="email" name="email" value="${(register.formData.email!'')}" autocomplete="email" placeholder="E-posta" />

            <#if !realm.registrationEmailAsUsername>
              <input class="n11-input" type="text" id="username" name="username" value="${(register.formData.username!'')}" autocomplete="username" placeholder="Kullanıcı Adı" />
            </#if>

            <input class="n11-input" type="password" id="password" name="password" autocomplete="new-password" placeholder="Şifre" />
            <input class="n11-input" type="password" id="password-confirm" name="password-confirm" autocomplete="new-password" placeholder="Şifre Tekrar" />
            <input class="n11-input" type="text" id="address" name="address" value="${(register.formData.address!'')}" autocomplete="street-address" placeholder="Adres" />
            <label class="n11-row">
              <input type="checkbox" required />
              <span>Üyelik koşullarını ve kişisel verilerin işlenmesine ilişkin aydınlatma metnini kabul ediyorum.</span>
            </label>

            <input class="n11-submit" type="submit" value="Üye Ol" />
          </form>
        </div>
      </div>
    </div>
  </#if>
</@layout.registrationLayout>
