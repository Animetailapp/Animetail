package eu.kanade.tachiyomi.ui.watchparty.servers

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.ForkRight
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.Button
import androidx.compose.ui.graphics.vector.ImageVector
import dev.icerock.moko.resources.StringResource
import tachiyomi.i18n.tail.TLMR

/** @param command what has to be written as it is, to copy it. */
internal class GuideStep(val text: StringResource, val command: String? = null, val link: String? = null)

internal enum class GuideDevice(val text: StringResource) {
    Phone(TLMR.strings.watch_party_guide_phone),
    Computer(TLMR.strings.watch_party_guide_computer),
}

/** The ways of publishing a server, from the easiest to the hardest in each device. */
internal enum class GuideMethod(
    val devices: Set<GuideDevice>,
    val icon: ImageVector,
    val title: StringResource,
    /** How hard it is and how long it takes. */
    val effort: StringResource,
    val needs: StringResource,
    val steps: List<GuideStep>,
) {
    Button(
        devices = GuideDevice.entries.toSet(),
        icon = Icons.Outlined.TouchApp,
        title = TLMR.strings.watch_party_guide_button,
        effort = TLMR.strings.watch_party_guide_button_effort,
        needs = TLMR.strings.watch_party_guide_button_needs,
        steps = listOf(
            GuideStep(TLMR.strings.watch_party_guide_account, link = CLOUDFLARE_SIGN_UP),
            GuideStep(TLMR.strings.watch_party_guide_github, link = GITHUB_SIGN_UP),
            GuideStep(TLMR.strings.watch_party_guide_button_open, link = DEPLOY_BUTTON),
            GuideStep(TLMR.strings.watch_party_guide_button_connect),
            GuideStep(TLMR.strings.watch_party_guide_button_confirm),
        ),
    ),
    Fork(
        devices = GuideDevice.entries.toSet(),
        icon = Icons.Outlined.ForkRight,
        title = TLMR.strings.watch_party_guide_fork,
        effort = TLMR.strings.watch_party_guide_fork_effort,
        needs = TLMR.strings.watch_party_guide_fork_needs,
        steps = listOf(
            GuideStep(TLMR.strings.watch_party_guide_account, link = CLOUDFLARE_SIGN_UP),
            GuideStep(TLMR.strings.watch_party_guide_github, link = GITHUB_SIGN_UP),
            GuideStep(TLMR.strings.watch_party_guide_fork_copy, link = "$REPOSITORY/fork"),
            GuideStep(TLMR.strings.watch_party_guide_fork_create, link = CLOUDFLARE_PANEL),
            GuideStep(TLMR.strings.watch_party_guide_fork_name, command = "watch-party"),
            GuideStep(TLMR.strings.watch_party_guide_fork_folder, command = SERVER_FOLDER),
            GuideStep(TLMR.strings.watch_party_guide_fork_deploy),
        ),
    ),
    Codespaces(
        devices = setOf(GuideDevice.Phone),
        icon = Icons.Outlined.Cloud,
        title = TLMR.strings.watch_party_guide_codespaces,
        effort = TLMR.strings.watch_party_guide_codespaces_effort,
        needs = TLMR.strings.watch_party_guide_codespaces_needs,
        steps = listOf(
            GuideStep(TLMR.strings.watch_party_guide_account, link = CLOUDFLARE_SIGN_UP),
            GuideStep(TLMR.strings.watch_party_guide_github, link = GITHUB_SIGN_UP),
            GuideStep(TLMR.strings.watch_party_guide_codespaces_open, link = REPOSITORY),
            GuideStep(
                TLMR.strings.watch_party_guide_codespaces_prepare,
                command = "cd $SERVER_FOLDER && npm install",
            ),
            GuideStep(TLMR.strings.watch_party_guide_codespaces_login, command = "npx wrangler login --device"),
            GuideStep(TLMR.strings.watch_party_guide_publish, command = "npx wrangler deploy"),
        ),
    ),
    Terminal(
        devices = setOf(GuideDevice.Computer),
        icon = Icons.Outlined.Terminal,
        title = TLMR.strings.watch_party_guide_terminal,
        effort = TLMR.strings.watch_party_guide_terminal_effort,
        needs = TLMR.strings.watch_party_guide_terminal_needs,
        steps = listOf(
            GuideStep(TLMR.strings.watch_party_guide_account, link = CLOUDFLARE_SIGN_UP),
            GuideStep(TLMR.strings.watch_party_guide_terminal_node, link = "https://nodejs.org"),
            GuideStep(TLMR.strings.watch_party_guide_terminal_download, link = REPOSITORY),
            GuideStep(TLMR.strings.watch_party_guide_terminal_open),
            GuideStep(TLMR.strings.watch_party_guide_terminal_install, command = "npm install"),
            GuideStep(TLMR.strings.watch_party_guide_terminal_login, command = "npx wrangler login"),
            GuideStep(TLMR.strings.watch_party_guide_publish, command = "npx wrangler deploy"),
        ),
    ),
    Termux(
        devices = setOf(GuideDevice.Phone),
        icon = Icons.Outlined.Terminal,
        title = TLMR.strings.watch_party_guide_termux,
        effort = TLMR.strings.watch_party_guide_termux_effort,
        needs = TLMR.strings.watch_party_guide_termux_needs,
        steps = listOf(
            GuideStep(TLMR.strings.watch_party_guide_account, link = CLOUDFLARE_SIGN_UP),
            GuideStep(TLMR.strings.watch_party_guide_termux_install, link = "https://termux.dev"),
            GuideStep(
                TLMR.strings.watch_party_guide_termux_debian,
                command = "pkg install proot-distro && proot-distro install debian && proot-distro login debian",
            ),
            GuideStep(
                TLMR.strings.watch_party_guide_termux_tools,
                command = "apt update && apt install -y git curl",
            ),
            GuideStep(TLMR.strings.watch_party_guide_termux_node, link = "https://nodejs.org/en/download"),
            GuideStep(
                TLMR.strings.watch_party_guide_termux_download,
                command = "git clone --depth 1 $REPOSITORY && cd Animetail/$SERVER_FOLDER && npm install",
            ),
            GuideStep(TLMR.strings.watch_party_guide_codespaces_login, command = "npx wrangler login --device"),
            GuideStep(TLMR.strings.watch_party_guide_publish, command = "npx wrangler deploy"),
        ),
    ),
}

/** What goes wrong most often, with its way out. */
internal enum class GuideProblem(val title: StringResource, val solution: StringResource) {
    Email(TLMR.strings.watch_party_problem_email, TLMR.strings.watch_party_problem_email_solution),
    Npm(TLMR.strings.watch_party_problem_npm, TLMR.strings.watch_party_problem_npm_solution),
    Scripts(TLMR.strings.watch_party_problem_scripts, TLMR.strings.watch_party_problem_scripts_solution),
    Build(TLMR.strings.watch_party_problem_build, TLMR.strings.watch_party_problem_build_solution),
    Folder(TLMR.strings.watch_party_problem_folder, TLMR.strings.watch_party_problem_folder_solution),
}

private const val SERVER_FOLDER = "tools/watch-party-server"
private const val REPOSITORY = "https://github.com/Animetailapp/Animetail"
private const val DEPLOY_BUTTON =
    "https://deploy.workers.cloudflare.com/?url=$REPOSITORY/tree/master/$SERVER_FOLDER"
private const val CLOUDFLARE_SIGN_UP = "https://dash.cloudflare.com/sign-up"
private const val CLOUDFLARE_PANEL = "https://dash.cloudflare.com"
private const val GITHUB_SIGN_UP = "https://github.com/signup"
