const base = {
    get() {
        const apiBase = process.env.VUE_APP_API_BASE || '/postgraduate/'
        return {
            url : apiBase,
            name: "postgraduate",
            indexUrl: apiBase + 'front/index.html'
        };
            },
    getProjectName(){
        return {
            projectName: "考研资源共享平台"
        } 
    }
}
export default base

