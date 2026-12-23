# Changelog

## [1.2.1](https://github.com/ronellsalunke/ModeLLM/compare/v1.2.0...v1.2.1) (2026-12-23)


### Bug Fixes

* **ui:** avoid slot-table mismatch in CatalogPullToRefreshGrid ([7e9b560](https://github.com/ronellsalunke/ModeLLM/commit/7e9b560c9d3baed0aba498f405a4bca2a08271bc))

## [1.2.0](https://github.com/ronellsalunke/ModeLLM/compare/v1.1.0...v1.2.0) (2026-12-22)


### Features

* **ui:** polish home app bar, filter sheet, and scroll-to-top ([e585053](https://github.com/ronellsalunke/ModeLLM/commit/e5850534b55a0ace56e6174e795a5b589342a043))
* **ui:** replace navigation tab icons with Phosphor fill vectors ([49c230f](https://github.com/ronellsalunke/ModeLLM/commit/49c230fabfed07b861d6148c8d7b816805ac8089))
* **ui:** restore search predictive back and per-item recent removal ([a1f763b](https://github.com/ronellsalunke/ModeLLM/commit/a1f763ba3bba26590032c755eeab831f5b4b30f9))
* **ui:** unify home top bar and add material 3 search ([8f842c0](https://github.com/ronellsalunke/ModeLLM/commit/8f842c02a3faba7c21a5392d6f9c87b90f698e52))
* **ui:** use extra-small uniform icon buttons in app bars ([5f287f2](https://github.com/ronellsalunke/ModeLLM/commit/5f287f258887f5d1e9b6b4949dccfdc74940e5ef))


### Bug Fixes

* **ui:** animate search overlay from top instead of top-left ([029725b](https://github.com/ronellsalunke/ModeLLM/commit/029725ba91d373b4bfa24be4a8da24e61b2b4b67))
* **ui:** match search back button and return to home tab from results ([2c5654e](https://github.com/ronellsalunke/ModeLLM/commit/2c5654ef1dfb6aff3eb5e32917a2df1db33bda8d))
* **ui:** scroll models list to top on any filter change ([16b0eec](https://github.com/ronellsalunke/ModeLLM/commit/16b0eecb8bfa59d60ae2f955261150e7b16d50f8))

## [1.1.0](https://github.com/ronellsalunke/ModeLLM/compare/v1.0.5...v1.1.0) (2026-12-18)


### Features

* **ui:** add catalog screen states and list loading shimmers ([26644ac](https://github.com/ronellsalunke/ModeLLM/commit/26644ac2f23c4e83c1a6b97ccc793cfd6b19af90))


### Performance Improvements

* **ui:** add lazy keys, contentTypes, and drop single-item LazyColumns ([3fd529b](https://github.com/ronellsalunke/ModeLLM/commit/3fd529bcac5938dec6fa6382ffa795415ab8dde7))
* **ui:** defer switch and floating tab animations out of composition ([f2a43a0](https://github.com/ronellsalunke/ModeLLM/commit/f2a43a004c517232c43562812d525235945700e6))
* **ui:** hoist CompositionLocals from lazy items and cache allocations ([83c7ae4](https://github.com/ronellsalunke/ModeLLM/commit/83c7ae45d81b4a0f6975f2b256b5091c35476f7f))
* **ui:** remove BoxWithConstraints subcomposition and flatten wrappers ([934c040](https://github.com/ronellsalunke/ModeLLM/commit/934c0404bcea81882b3c1a5d37b5547471f0df01))
* **ui:** replace non-suspending effects and guard idle tickers ([5080ba3](https://github.com/ronellsalunke/ModeLLM/commit/5080ba3e5340e523d2b36db324c7f016d1625972))
