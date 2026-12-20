# Dermaİz Maestro E2E Testleri

```text
maestro/
├── android/
│   ├── login_flow.yaml
│   ├── register_flow.yaml
│   ├── patient_app_flow.yaml
│   └── doctor_app_flow.yaml
├── ios/
│   ├── login_flow.yaml
│   ├── register_flow.yaml
│   ├── patient_app_flow.yaml
│   └── doctor_app_flow.yaml
└── scripts/
    ├── run_all.sh
    └── setup_test_accounts.py
```

## Çalıştırma

Tüm test hesaplarını hazırlayıp Android ve iOS akışlarını sırayla çalıştırmak için:

```bash
bash maestro/scripts/run_all.sh
```

Tek bir akışı çalıştırmak için:

```bash
maestro --platform android test maestro/android/login_flow.yaml
maestro --platform ios test maestro/ios/login_flow.yaml
```
