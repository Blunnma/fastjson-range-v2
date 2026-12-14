---
id:version-matrix
title: Fastjson version and utilization chain matrix
category: Basics
navLabel: Version and exploit chain matrix
navOrder: -1
learnOrder: -1
difficulty: Beginner
affected: "all"
dependencies:
scenario:
businessEndpoint:
businessField:
summary: Sort out the applicability of main application chains by version to facilitate the selection of training environment.
versions: all
---

# Fastjson version and utilization chain matrix

## Version matrix (for teaching)
| Version | Typical Chain |
|---|---|
| <=1.2.24 | TemplatesImpl, autoType basics |
| 1.2.25~1.2.47 | JNDI + Class cache, BCEL, MyBatis-BCEL, C3P0 |
| 1.2.48~1.2.68 | Commons-IO reading and writing, part of JNDI |
| 1.2.68~1.2.80 | AspectJ file reading, Commons-IO variant |
| 1.2.76~1.2.83 | Groovy class loading |
| Depends on mysql 5.1.x | MySQL JDBC deserialization |

> The version matrix needs to be updated with actual testing; different dependency combinations will affect availability.