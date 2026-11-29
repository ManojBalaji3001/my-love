package com.mb.mylove.crypto

/**
 * The public half of the admin key, RSA 3072-bit, as base64 X.509. The app can only encrypt with
 * it. The private half is held by the owner and is never in this repository or in the app; see
 * docs/ADMIN_PANEL.md, "Encrypted data".
 */
const val ADMIN_PUBLIC_KEY =
    "MIIBojANBgkqhkiG9w0BAQEFAAOCAY8AMIIBigKCAYEA0HnkhSZV2x0NoHxHftT18d2nh4jHGUcxp6Qcc6GTOjE/Zvd3y0ELAOg0wSSDQnHJkJP0v21wgG+RI88z3Vcj5rJj2p8APNhakaOf/M94ky8rBqMy4GT/vHjMYwVHjorXu2bhhwgCzrpzrjZ0ZTQzHXAkR+okjpfMCQVkGKfOzwzAUM2OuNVp34KZ4/IMvyU5lPg9mdVSZF+QH7Y3uUTIfo6Gz0Ed6VvXcFAGXXCJGsJiKLhVPioyZ69YVwZvgi5kouSpzqz5w8DCBl9BxIzc4SjevKHol7+tSMBFdhbqzmE6s/03o0lVazdhea/f18LcAX52Y90JJ0NXpkTisdq9TWZxWFWaV29I3/8U8UXxuh3gxx4nUfsbpKMmcnKyB0QmNw8SeH+fsBM5mXQip3OZJ6cNyZ6T4Z83XMB+yQtEqqS1/Wg+ER0Aet6i/Bz0Ns5L4yNpP+O2+u6WnMv3PkbgzbDqpeuxn1xAzf5dE0k9MZed0jnvWbmlo0LPIYSyASVpAgMBAAE="
