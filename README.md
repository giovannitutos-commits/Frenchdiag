# FrenchDiag

App Android de diagnóstico para veículos PSA (Peugeot/Citroën) e OBD-II via adaptador ELM327 (Bluetooth SPP ou Wi-Fi).

- Pacote `br.com.frenchdiag` · versão atual **3.2.28** (versionCode 118)
- Build: GitHub Actions (`.github/workflows/build.yml`) → artefato `FrenchDiag-3.2.28-APK`
- Histórico de versões: [CHANGELOG.md](CHANGELOG.md) · notas antigas em `docs/historico/`

## Compilar

```
gradle :app:assembleRelease
```

Assinatura: por padrão usa `signing/preview.keystore` (permite instalar por cima da versão atual).
Para usar chave privada, defina `FD_KEYSTORE_FILE`, `FD_KEYSTORE_PASSWORD`, `FD_KEY_ALIAS` e `FD_KEY_PASSWORD`
(no GitHub: secrets `FD_KEYSTORE_B64`, `FD_KEYSTORE_PASSWORD`, `FD_KEY_ALIAS`, `FD_KEY_PASSWORD`).
**Atenção:** trocar a chave exige desinstalar o app antes (os dados locais são perdidos).

Testes completos: workflow manual com `full_tests = true`, ou `gradle :app:testReleaseUnitTest`.
