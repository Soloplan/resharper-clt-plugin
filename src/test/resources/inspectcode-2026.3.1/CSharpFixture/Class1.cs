using System;
using System.Collections.Immutable;
using System.Net.Http;
using System.Threading.Tasks;

namespace CSharpFixture;

public static class Sample
{
    public static async Task<string> DownloadAsync(string url)
    {
        using var client = new HttpClient();
        return await client.GetStringAsync(url);
    }

    public static ImmutableArray<int> CreateValues()
    {
        return new ImmutableArray<int> { 1, 2 };
    }

    public static int[] CreateBuffer(char length)
    {
        return new int[length];
    }

    public static void DisposeResult()
    {
        using var result = Task.FromResult<IDisposable>(new HttpClient());
    }
}
